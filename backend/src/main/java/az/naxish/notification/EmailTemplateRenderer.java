package az.naxish.notification;

import az.naxish.common.money.MoneyDto;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.Locale;

@Component
@RequiredArgsConstructor
public class EmailTemplateRenderer {

    private final MessageSource messages;

    public EmailMessage otpCode(String to, String code, long ttlMinutes, boolean emailChange, Locale locale) {
        String prefix = emailChange ? "email.otp.change." : "email.otp.signin.";
        String subject = messages.getMessage(prefix + "subject", null, locale);
        String intro = messages.getMessage(prefix + "intro", null, locale);
        String expiry = messages.getMessage("email.otp.expiry", new Object[]{ttlMinutes}, locale);
        String ignore = messages.getMessage("email.otp.ignore", null, locale);
        String text = intro + "\n\n" + code + "\n\n" + expiry + "\n" + ignore;
        String html = layout(subject, "<p>" + escape(intro) + "</p>"
                + "<p style=\"font-size:28px;font-weight:700;letter-spacing:6px;margin:24px 0\">" + escape(code) + "</p>"
                + "<p>" + escape(expiry) + "</p><p style=\"color:#666\">" + escape(ignore) + "</p>");
        return new EmailMessage(to, subject, text, html);
    }

    public EmailMessage emailChangedNotice(String to, String maskedNewEmail, Locale locale) {
        String subject = messages.getMessage("email.changed.subject", null, locale);
        String body = messages.getMessage("email.changed.body", new Object[]{maskedNewEmail}, locale);
        return new EmailMessage(to, subject, body, layout(subject, "<p>" + escape(body) + "</p>"));
    }

    public EmailMessage dealEmail(String to, String title, MoneyDto price, MoneyDto retail, String percent, String offerUrl,
                                  String settingsUrl, boolean early, Locale locale) {
        String subject = messages.getMessage("email.deal.subject", new Object[]{percent, title}, locale);
        String lead = messages.getMessage(early ? "email.deal.early" : "email.deal.intro", null, locale);
        String cta = messages.getMessage("email.deal.cta", null, locale);
        String manage = messages.getMessage("email.deal.manage", null, locale);
        String priceLine = price.amount() + " " + price.currency() + "  (" + retail.amount() + " " + retail.currency() + ")";
        String text = lead + "\n\n" + title + "\n" + priceLine + "\n\n" + cta + ": " + offerUrl + "\n\n" + manage + " " + settingsUrl;
        String html = layout(subject, "<p>" + escape(lead) + "</p>"
                + "<p style=\"font-size:20px;font-weight:700;margin:16px 0 4px\">" + escape(title) + "</p>"
                + "<p style=\"margin:0 0 20px\"><b>" + escape(price.amount() + " " + price.currency()) + "</b> "
                + "<s style=\"color:#888\">" + escape(retail.amount() + " " + retail.currency()) + "</s></p>"
                + "<p><a href=\"" + escape(offerUrl) + "\" style=\"display:inline-block;background:#0e1116;color:#fff;padding:12px 20px;"
                + "border-radius:999px;text-decoration:none;font-weight:600\">" + escape(cta) + "</a></p>"
                + "<p style=\"color:#888;font-size:12px;margin-top:24px\"><a href=\"" + escape(settingsUrl) + "\" style=\"color:#888\">"
                + escape(manage) + "</a></p>");
        return new EmailMessage(to, subject, text, html);
    }

    private static String layout(String title, String content) {
        return "<!doctype html><html><body style=\"font-family:-apple-system,Segoe UI,Roboto,sans-serif;color:#0e1116\">"
                + "<h2 style=\"margin:0 0 16px\">" + escape(title) + "</h2>" + content + "<p style=\"color:#999;font-size:12px\">Naxış</p></body></html>";
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value);
    }
}
