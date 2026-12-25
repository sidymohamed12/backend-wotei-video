package sn.wotei.video.rencontre.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FiltreChatTest {

    @ParameterizedTest
    @CsvSource({
        "va sur https://site.example/a?b=1 vite, va sur [masqué] vite",
        "www.site.com, [masqué]",
        "mon insta.com/awa, mon [masqué]",
        "ecris a awa.diop@example.com, ecris a [masqué]",
        "77 123 45 67, [masqué]",
        "+221 77-123-45-67 merci, [masqué] merci"
    })
    void should_mask_contact_details(String texte, String attendu) {
        assertThat(FiltreChat.filtrer(texte)).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Salut, ça va ?", "J'ai 25 ans", "Nanga def", "en 2026...", "ok.merci"})
    void should_keep_ordinary_text(String texte) {
        assertThat(FiltreChat.filtrer(texte)).isEqualTo(texte);
    }
}
