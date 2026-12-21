package zm.notification.template;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Owns the transactional email templates — the whole point of centralising
 * notifications here. Producers send a {@code template} id + {@code params};
 * this renders the subject + HTML body. Brand strings come from the realm so
 * one template serves every product.
 *
 * <p>Deliberately a plain switch for now (few templates, no external engine).
 * When the set grows, swap the body for a real engine (Thymeleaf / Mustache)
 * behind this same interface — callers don't change.
 */
@Component
public class TemplateRenderer {

    public RenderedEmail render(String template, String realm, Map<String, Object> params) {
        String brand = brandFor(realm);
        return switch (template) {
            // Pre-rendered by the caller (e.g. ivy-events-be's rich domain
            // emails). We just dispatch subject + html as-is. A stepping stone
            // until those templates move here too.
            case "RAW" -> new RenderedEmail(str(params, "subject"), str(params, "html"));
            case "EMAIL_VERIFICATION" -> verification(brand, str(params, "code"), Lang.of(params));
            case "PASSWORD_RESET" -> passwordReset(brand, str(params, "code"), Lang.of(params));
            case "TEMP_PASSWORD" -> new RenderedEmail(
                    "Your " + brand + " account",
                    wrap("<p>Your account has been created. Use this temporary password to log in:</p>"
                            + code(str(params, "tempPassword"))
                            + "<p>You'll be asked to change it after your first login.</p>"));
            default -> throw new IllegalArgumentException("Unknown email template: " + template);
        };
    }

    /**
     * The language a code email is written in: {@code params.lang} as the
     * person's screen was (mk, sq, en). Anything else, or none — an older
     * producer — is English, as these emails were before (Zoran, 20.12:
     * a Macedonian signup got its code in English).
     */
    enum Lang {
        MK, SQ, EN;

        static Lang of(Map<String, Object> params) {
            Object v = params == null ? null : params.get("lang");
            String l = v == null ? "" : String.valueOf(v).trim().toLowerCase(java.util.Locale.ROOT);
            if (l.startsWith("mk")) return MK;
            if (l.startsWith("sq")) return SQ;
            return EN;
        }
    }

    private static RenderedEmail verification(String brand, String code, Lang lang) {
        return switch (lang) {
            case MK -> new RenderedEmail(
                    "Вашиот код за потврда за " + brand,
                    wrap("<p>Вашиот код за потврда е:</p>" + code(code)
                            + "<p>Кодот важи 10 минути.</p>"));
            case SQ -> new RenderedEmail(
                    "Kodi juaj i verifikimit për " + brand,
                    wrap("<p>Kodi juaj i verifikimit është:</p>" + code(code)
                            + "<p>Kodi skadon pas 10 minutash.</p>"));
            case EN -> new RenderedEmail(
                    "Your " + brand + " verification code",
                    wrap("<p>Your verification code is:</p>" + code(code)
                            + "<p>It expires in 10 minutes.</p>"));
        };
    }

    private static RenderedEmail passwordReset(String brand, String code, Lang lang) {
        return switch (lang) {
            case MK -> new RenderedEmail(
                    "Нова лозинка за " + brand,
                    wrap("<p>За да поставите нова лозинка, внесете го овој код:</p>" + code(code)
                            + "<p>Кодот важи 10 минути. Ако не побаравте нова лозинка, игнорирајте ја оваа порака.</p>"));
            case SQ -> new RenderedEmail(
                    "Rivendosni fjalëkalimin për " + brand,
                    wrap("<p>Për të vendosur një fjalëkalim të ri, shkruani këtë kod:</p>" + code(code)
                            + "<p>Kodi skadon pas 10 minutash. Nëse nuk e kërkuat këtë, injorojeni këtë email.</p>"));
            case EN -> new RenderedEmail(
                    "Reset your " + brand + " password",
                    wrap("<p>To reset your password, enter this code:</p>" + code(code)
                            + "<p>It expires in 10 minutes. If you didn't request a reset, ignore this email.</p>"));
        };
    }

    private static String brandFor(String realm) {
        if (realm == null) return "ZM";
        return switch (realm) {
            case "event-app" -> "Ivy Events";
            default -> realm;
        };
    }

    private static String str(Map<String, Object> params, String key) {
        Object v = params == null ? null : params.get(key);
        if (v == null) throw new IllegalArgumentException("Missing template param '" + key + "'");
        return String.valueOf(v);
    }

    private static String code(String value) {
        return "<p style=\"font-size:20px;font-weight:bold;letter-spacing:3px;\">"
                + escape(value) + "</p>";
    }

    private static String wrap(String inner) {
        return "<div style=\"font-family:Arial,sans-serif;font-size:15px;color:#222;\">" + inner + "</div>";
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
