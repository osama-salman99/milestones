package work.osmosis.milestones.help;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The app's own address, for links in notifications and as the push sender's contact: the setting
 * {@code milestones.site-url} when given, otherwise {@code https://milestones.<the site's domain>}.
 */
@Component
public class SiteAddress {

    private final String url;

    public SiteAddress(@Value("${milestones.site-url:}") String url,
                       @Value("${osmosis.auth.domain:${BASE_DOMAIN:}}") String domain) {
        String u = !url.isBlank() ? url : domain.isBlank() ? "" : "https://milestones." + domain;
        this.url = u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
    }

    /** Without a trailing slash; empty when neither the address nor the domain is set. */
    public String url() {
        return url;
    }
}
