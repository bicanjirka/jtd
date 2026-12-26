package td;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TowerDefenseTest {

    @Test
    void theWelcomeTextKeepsOnlyTheKeysNoButtonShowsAndNamesNoDevPanel() {
        assertThat(TowerDefense.welcomeText()).contains("esc - cancel placing").doesNotContain("dev panel");
    }
}
