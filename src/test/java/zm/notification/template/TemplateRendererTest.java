package zm.notification.template;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TemplateRendererTest {

    private final TemplateRenderer renderer = new TemplateRenderer();

    @Test
    void emailVerification_carriesCodeAndBrand() {
        RenderedEmail r = renderer.render("EMAIL_VERIFICATION", "event-app", Map.of("code", "123456"));

        assertThat(r.subject()).contains("Ivy Events").containsIgnoringCase("verification");
        assertThat(r.htmlBody()).contains("123456");
    }

    @Test
    void passwordReset_carriesCode() {
        RenderedEmail r = renderer.render("PASSWORD_RESET", "event-app", Map.of("code", "654321"));

        assertThat(r.subject()).containsIgnoringCase("reset").contains("Ivy Events");
        assertThat(r.htmlBody()).contains("654321");
    }

    @Test
    void tempPassword_carriesPassword() {
        RenderedEmail r = renderer.render("TEMP_PASSWORD", "event-app", Map.of("tempPassword", "Abc123!"));

        assertThat(r.htmlBody()).contains("Abc123!");
    }

    @Test
    void raw_passesSubjectAndHtmlUnchanged() {
        RenderedEmail r = renderer.render("RAW", "event-app",
                Map.of("subject", "Hello", "html", "<p>Body</p>"));

        assertThat(r.subject()).isEqualTo("Hello");
        assertThat(r.htmlBody()).isEqualTo("<p>Body</p>");
    }

    @Test
    void passwordChanged_isWrittenInThreeLanguages() {
        assertThat(renderer.render("PASSWORD_CHANGED", "event-app", Map.of("lang", "mk")).subject())
                .isEqualTo("Лозинката за Ivy Events е променета");
        assertThat(renderer.render("PASSWORD_CHANGED", "event-app", Map.of("lang", "sq")).subject())
                .isEqualTo("Fjalëkalimi për Ivy Events u ndryshua");
        assertThat(renderer.render("PASSWORD_CHANGED", "event-app", Map.of()).subject())
                .isEqualTo("Your Ivy Events password was changed");
    }

    @Test
    void rsvpReminder_isInTheGuestsLanguage_withTheirLink() {
        RenderedEmail r = renderer.render("RSVP_REMINDER", "event-app", Map.of(
                "guestName", "Ана <b>", "eventName", "Свадба", "rsvpDeadline", "2026-09-01T18:00",
                "locale", "mk", "link", "https://ivy.example/mk/invitations/x?eventId=1&g=abc"));

        assertThat(r.subject()).isEqualTo("Ќе дојдете ли? Свадба");
        assertThat(r.htmlBody()).contains("Ана &lt;b&gt;").contains("01.09.2026")
                .contains("href=\"https://ivy.example/mk/invitations/x?eventId=1&amp;g=abc\"");
    }

    @Test
    void rsvpReminder_withoutDeadlineOrLink_leavesThemOut() {
        RenderedEmail r = renderer.render("RSVP_REMINDER", "event-app", Map.of(
                "guestName", "Ana", "eventName", "Wedding", "rsvpDeadline", "null",
                "locale", "en", "link", "javascript:alert(1)"));

        assertThat(r.htmlBody()).doesNotContain("null").doesNotContain("href").doesNotContain("Please answer by");
    }

    @Test
    void unknownRealm_usesRealmNameAsBrand() {
        RenderedEmail r = renderer.render("EMAIL_VERIFICATION", "presmetko-app", Map.of("code", "1"));

        assertThat(r.subject()).contains("presmetko-app");
    }

    @Test
    void htmlInCode_isEscaped() {
        RenderedEmail r = renderer.render("EMAIL_VERIFICATION", "event-app", Map.of("code", "<b>x</b>"));

        assertThat(r.htmlBody()).contains("&lt;b&gt;x&lt;/b&gt;").doesNotContain("<b>x</b>");
    }

    @Test
    void missingRequiredParam_throws() {
        assertThatThrownBy(() -> renderer.render("EMAIL_VERIFICATION", "event-app", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("code");
    }

    @Test
    void unknownTemplate_throws() {
        assertThatThrownBy(() -> renderer.render("NOPE", "event-app", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NOPE");
    }

    @Test
    void codeEmails_followTheLanguageTheyWereAskedIn() {
        RenderedEmail mk = renderer.render("EMAIL_VERIFICATION", "event-app", Map.of("code", "111111", "lang", "mk"));
        assertThat(mk.subject()).isEqualTo("Вашиот код за потврда за Ivy Events");
        assertThat(mk.htmlBody()).contains("111111", "Кодот важи 10 минути");

        RenderedEmail sq = renderer.render("PASSWORD_RESET", "event-app", Map.of("code", "222222", "lang", "sq"));
        assertThat(sq.subject()).isEqualTo("Rivendosni fjalëkalimin për Ivy Events");
        assertThat(sq.htmlBody()).contains("222222");

        RenderedEmail reset = renderer.render("PASSWORD_RESET", "event-app", Map.of("code", "333333", "lang", "mk"));
        assertThat(reset.subject()).isEqualTo("Нова лозинка за Ivy Events");
    }

    @Test
    void codeEmails_withNoOrUnknownLanguage_stayEnglish() {
        assertThat(renderer.render("EMAIL_VERIFICATION", "event-app", Map.of("code", "1")).subject())
                .isEqualTo("Your Ivy Events verification code");
        assertThat(renderer.render("PASSWORD_RESET", "event-app", Map.of("code", "1", "lang", "de")).subject())
                .isEqualTo("Reset your Ivy Events password");
    }
}
