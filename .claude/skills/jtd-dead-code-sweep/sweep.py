"""Finds production code that only tests call, or nothing calls, in a compiled jTD checkout.

Run from the repository root after `mvn -q test-compile`:  python .claude/skills/jtd-dead-code-sweep/sweep.py
Flags: --all also lists what kept.txt keeps; --records also lists record accessors only tests read.
A kept.txt entry that matches no candidate is printed as `stale`: what it kept is now used or gone.

Four checks, each against target/classes (production) and target/test-classes (tests):
- methods and constructors whose name and descriptor no production constant pool references (an override counts as
  used when any call of that name and descriptor exists, so this finds fewer, never false, members);
- fields no production Fieldref reads, compile-time constants aside;
- classes no other production class names (a type in a descriptor, a supertype, an annotation, a method handle);
- static final constants, which javac inlines, by how often their name occurs in src/main and .claude/skills.
Each candidate is marked `skill?` when its name occurs in a .claude/skills source: those tools compile against
target/classes by hand, so a bytecode check cannot see them; read the hit before deleting.
"""
import collections
import glob
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SKIPPED_METHODS = {'main', 'values', 'valueOf', 'toString', 'equals', 'hashCode'}
# Swing and AWT call these on our overrides; no constant pool of ours names them.
CALLBACKS = {'getBorderInsets', 'paintBorder', 'addLayoutComponent', 'removeLayoutComponent', 'layoutContainer',
             'minimumLayoutSize', 'preferredLayoutSize', 'getMinimumSize', 'getPreferredSize', 'getMaximumSize'}
ANONYMOUS = re.compile(r'\$\d+$')
MEMBER_REF = re.compile(r'=\s+(Methodref|InterfaceMethodref|Fieldref)\s+\S+\s+//\s+(\S+)')
DECL_METHOD = re.compile(r'^  (?P<sig>[^=\n]*?)\((?P<args>[^)]*)\)[^;\n]*;\n    descriptor: (?P<desc>\S+)\n'
                         r'    flags: \((?P<flags>[^)]*)\)(?P<fl>[^\n]*)', re.M)
DECL_FIELD = re.compile(r'^  (?P<sig>[^(=\n]*?);\n    descriptor: (?P<desc>\S+)\n    flags: \((?P<flags>[^)]*)\)'
                        r'(?P<fl>[^\n]*)\n(?P<attrs>(?:    .*\n)*)', re.M)
SLASHED_TYPE = re.compile(r'L(td/[\w/$]+)[;<]')
NAMED_OWNER = re.compile(r'// (?:class|Method|InterfaceMethod|Field|REF_\w+) "?\[*L?(td/[\w/$]+)')
DOTTED_TYPE = re.compile(r'\btd\.[\w.$]*[\w$]')
CONSTANT_DECL = re.compile(r'^\s*((?:(?:private|public|protected|static|final)\s+)+)[\w<>\[\], .?]+?\s+'
                           r'([A-Z][A-Z0-9_]+)\s*=', re.M)
UPPER_WORD = re.compile(r'\b[A-Z][A-Z0-9_]+\b')


def class_files(directory):
    return sorted(glob.glob(os.path.join(directory, '**', '*.class'), recursive=True))


def sources(directory):
    return sorted(glob.glob(os.path.join(directory, '**', '*.java'), recursive=True))


def read(path):
    with open(path, encoding='utf-8') as handle:
        return handle.read()


def disassembled(directory):
    """Each class's `javap -p -v -c` text, by its slashed name."""
    files = class_files(directory)
    text = []
    for start in range(0, len(files), 120):
        run = subprocess.run(['javap', '-p', '-v', '-c'] + files[start:start + 120], capture_output=True, text=True,
                             encoding='utf-8', errors='replace')
        text.append(run.stdout)
    by_class = {}
    for block in re.split(r'\n(?=Classfile )', '\n'.join(text)):
        name = re.search(r'this_class: #\d+\s+// (\S+)', block)
        if name:
            by_class[name.group(1)] = block
    return by_class


def member_refs(block):
    refs = set()
    for kind, symbol in MEMBER_REF.findall(block):
        head, _, desc = symbol.partition(':')
        owner, _, name = head.rpartition('.')
        refs.add((owner or '?', name.strip('"'), 'F' if kind == 'Fieldref' else desc))
    return refs


def class_refs(block):
    """The classes a block names, leaving out the nest bookkeeping every outer class carries for its inner ones."""
    block = re.sub(r'\nInnerClasses:\n(?:  .*\n?)*', '\n', block)
    block = re.sub(r'\nNestMembers:\n(?:  .*\n?)*', '\n', block)
    block = re.sub(r'\nNestHost: .*', '\n', block)
    block = re.sub(r'^Classfile .*$', '', block, flags=re.M)
    dotted = {name.replace('.', '/') for name in DOTTED_TYPE.findall(block)}
    return set(SLASHED_TYPE.findall(block)) | set(NAMED_OWNER.findall(block)) | dotted


def dotted(cls):
    return cls.replace('/', '.')


def bytecode_candidates(main, test, with_records):
    main_refs = set().union(*(member_refs(b) for b in main.values()))
    test_refs = set().union(*(member_refs(b) for b in test.values()))
    main_calls = {(name, desc) for _, name, desc in main_refs}
    test_calls = {(name, desc) for _, name, desc in test_refs}
    found = []
    for cls, block in main.items():
        if ANONYMOUS.search(cls):
            continue
        is_enum = ' extends java.lang.Enum<' in block
        is_record = ' extends java.lang.Record' in block
        is_annotation = 'ACC_ANNOTATION' in block.split('{', 1)[0]
        for decl in DECL_METHOD.finditer(block):
            name, desc, flags = decl.group('sig').split()[-1], decl.group('desc'), decl.group('fl')
            if ('SYNTHETIC' in flags or 'BRIDGE' in flags or name.startswith('lambda$') or name in SKIPPED_METHODS
                    or name in CALLBACKS or is_annotation):
                continue
            if name == dotted(cls):
                if (cls, '<init>', desc) in main_refs or (desc == '()V' and 'ACC_PRIVATE' in flags):
                    continue
                tested = (cls, '<init>', desc) in test_refs
                name = '<init>'
            else:
                if (name, desc) in main_calls:
                    continue
                tested = (name, desc) in test_calls
                if is_record and not with_records and desc.startswith('()') and re.search(
                        r'^  private final .+ ' + re.escape(name) + ';$', block, re.M):
                    continue
            found.append(('method', cls, name, desc, tested))
        for decl in DECL_FIELD.finditer(block):
            name, flags = decl.group('sig').split()[-1], decl.group('fl')
            if (name == '{}' or 'SYNTHETIC' in flags or name.startswith('$') or 'ConstantValue' in decl.group('attrs')
                    or (is_enum and 'ACC_ENUM' in flags) or (cls, name, 'F') in main_refs):
                continue
            found.append(('field', cls, name, decl.group('desc'), (cls, name, 'F') in test_refs))
    named = collections.defaultdict(set)
    for cls, block in main.items():
        for ref in class_refs(block):
            if ref != cls:
                named[ref].add(cls)
    named_in_tests = set().union(*(class_refs(b) for b in test.values()))
    for cls, block in main.items():
        if named[cls] or ANONYMOUS.search(cls) or re.search(r'static void main\(java\.lang\.String(\[\]|\.\.\.)\)', block):
            continue
        found.append(('class', cls, '', '', cls in named_in_tests))
    return found


def constant_candidates():
    main_sources = sources('src/main/java')
    words = collections.Counter()
    for path in main_sources + sources('.claude/skills'):
        words.update(UPPER_WORD.findall(read(path)))
    test_words = collections.Counter()
    for path in sources('src/test/java'):
        test_words.update(UPPER_WORD.findall(read(path)))
    declared = []
    for path in main_sources:
        for decl in CONSTANT_DECL.finditer(read(path)):
            if 'static' in decl.group(1) and 'final' in decl.group(1):
                cls = os.path.relpath(path, 'src/main/java').replace(os.sep, '/')[:-len('.java')]
                declared.append((cls, decl.group(2)))
    declarations = collections.Counter(name for _, name in declared)
    return [('constant', cls, name, '', test_words[name] > 0) for cls, name in declared
            if words[name] - declarations[name] <= 0]


def kept():
    entries = set()
    with open(os.path.join(HERE, 'kept.txt'), encoding='utf-8') as handle:
        for line in handle:
            entry = line.split('#', 1)[0].strip()
            if entry:
                entries.add(entry)
    return entries


def skill_words():
    text = '\n'.join(read(path) for path in sources('.claude/skills'))
    return set(re.findall(r'\b\w+\b', text))


def main_entry():
    args = set(sys.argv[1:])
    if not os.path.isdir('target/classes') or not os.path.isdir('target/test-classes'):
        sys.exit('Run from the repository root after `mvn -q test-compile`.')
    main = disassembled('target/classes')
    test = disassembled('target/test-classes')
    found = bytecode_candidates(main, test, '--records' in args) + constant_candidates()
    keep = kept()
    in_skills = skill_words()
    shown = 0
    matched = set()
    for kind, cls, name, desc, tested in sorted(found, key=lambda f: (f[4], f[0], f[1], f[2])):
        key = cls + ('.' + name if name else '')
        is_kept = key in keep or cls in keep
        matched |= {key, cls} & keep
        if is_kept and '--all' not in args:
            continue
        simple = name if name and name != '<init>' else cls.rsplit('/', 1)[-1].split('$')[-1]
        marks = ['tests only' if tested else 'nothing']
        if simple in in_skills:
            marks.append('skill?')
        if is_kept:
            marks.append('kept')
        print('\t'.join([kind, key + desc, ', '.join(marks)]))
        shown += 1
    for entry in sorted(keep - matched):
        print('stale\t' + entry + '\tkept.txt keeps what is now used or gone: delete the line')
    print(f'{shown} candidates' + ('' if '--all' in args else f' ({len(keep)} kept entries hidden; --all shows them)'),
          file=sys.stderr)


if __name__ == '__main__':
    main_entry()
