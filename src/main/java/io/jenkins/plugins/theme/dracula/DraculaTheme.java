package io.jenkins.plugins.theme.dracula;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import io.jenkins.plugins.thememanager.Theme;
import io.jenkins.plugins.thememanager.ThemeManagerFactory;
import java.util.List;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;

/** Dracula Classic, the dark theme. */
public class DraculaTheme extends AbstractDraculaTheme {

    static final String KEY = "dracula";

    @DataBoundConstructor
    public DraculaTheme() {
        // Stapler
    }

    @Override
    public Theme getTheme() {
        return Theme.builder()
                .withCssUrls(List.of(getVersionedCssUrl()))
                // Bootstrap 5 pages read this to switch to the dark color mode
                .withProperty("bootstrap", "theme", "dark")
                .build();
    }

    @Extension
    // draculaSystem is the symbol of the removed Dracula (System) theme, JCasC reports it as obsolete
    @Symbol({"dracula", "draculaSystem"})
    public static class DescriptorImpl extends DraculaThemeDescriptor {

        @Override
        public String getThemeKey() {
            return KEY;
        }

        @Override
        public ThemeManagerFactory getInstance() {
            return new DraculaTheme();
        }

        @NonNull
        @Override
        public String getDisplayName() {
            return "Dracula";
        }
    }
}
