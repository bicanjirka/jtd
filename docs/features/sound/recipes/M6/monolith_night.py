"""The Monolith's fight as the game plays it: the version `night` of `monolith_lift.py`, which the owner chose, cut into its stems."""

from recipes.M6.monolith import publish_stems
from recipes.M6.monolith_lift import NIGHT, lifted
from recipes.music.review import report
from recipes.music.score import asked

if __name__ == '__main__':
    take = asked('M6')
    fight = lifted(1, NIGHT)
    report(fight)
    if take:
        publish_stems(fight, take, 'recipes/M6/monolith_night.py')
