package io.jenkins.plugins.theme.dracula;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;

import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import io.jenkins.plugins.thememanager.ThemeSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.htmlunit.HttpMethod;
import org.htmlunit.Page;
import org.htmlunit.WebRequest;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class DraculaThemeTest {

    @Test
    void servesStylesheet(JenkinsRule j) throws Exception {
        String css = stylesheet(j);
        assertThat(css, containsString("--dracula-background: #282a36"));
        assertThat(css, containsString("--dracula-background: #fffbeb"));
    }

    @Test
    void servesOnlyTheStylesheet(JenkinsRule j) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.assertFails("theme-dracula/other.css", 404);
            wc.assertFails("theme-dracula/META-INF/MANIFEST.MF", 404);
        }
    }

    @Test
    void servesStylesheetOnlyOnGet(JenkinsRule j) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.setThrowExceptionOnFailingStatusCode(false);
            WebRequest request = new WebRequest(wc.createCrumbedUrl("theme-dracula/dracula.css"), HttpMethod.POST);
            assertThat(wc.getPage(request).getWebResponse().getStatusCode(), is(404));
        }
    }

    @Test
    void cssUrlChangesWithContent(JenkinsRule j) {
        assertThat(AbstractDraculaTheme.cssVersion(), matchesPattern("[0-9a-f]{8}"));
        for (AbstractDraculaTheme theme : List.of(new DraculaTheme(), new DraculaLightTheme())) {
            assertThat(
                    theme.getTheme().getCssUrls(),
                    contains(endsWith("dracula.css?v=" + AbstractDraculaTheme.cssVersion())));
        }
    }

    @Test
    void setsBootstrapColorMode(JenkinsRule j) throws Exception {
        assertBootstrapColorMode(j, new DraculaTheme(), "dark");
        assertBootstrapColorMode(j, new DraculaLightTheme(), "light");
    }

    private static void assertBootstrapColorMode(JenkinsRule j, AbstractDraculaTheme theme, String expectedMode)
            throws Exception {
        ThemeManagerPageDecorator.get().setTheme(ThemeSelection.of(theme));
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.getOptions().setCssEnabled(false);
            HtmlPage page = wc.goTo("");
            assertThat(
                    page.executeJavaScript("window.getThemeManagerProperty('bootstrap', 'theme')")
                            .getJavaScriptResult(),
                    is(expectedMode));
        }
    }

    @Test
    void stylesheetCoversEveryTheme(JenkinsRule j) throws Exception {
        List<Rule> rules = rules(stylesheet(j));
        String dracula = selectors(DraculaTheme.KEY);
        String light = selectors(DraculaLightTheme.KEY);

        assertThat(
                rules.stream().map(Rule::prelude).toList(),
                contains(light, dracula, String.join(", ", dracula, light)));

        // Dracula overrides every property set by Alucard
        Set<String> alucard = properties(rules.get(0).body());
        assertThat(alucard.size(), greaterThan(20));
        assertThat(alucard, everyItem(is(in(properties(rules.get(1).body())))));
    }

    @Test
    void stylesheetSetsEveryElevation(JenkinsRule j) throws Exception {
        // Without these, Jenkins 2.593 and newer fall back to the light backgrounds of core
        List<Rule> rules = rules(stylesheet(j));
        String tokens = rules.get(rules.size() - 1).body();
        for (int level = 1; level <= 4; level++) {
            assertThat(tokens, containsString("--elevation-" + level + "-background: var(--dracula-"));
        }
    }

    @Test
    void pagesUseTheThemeKey(JenkinsRule j) throws Exception {
        ThemeManagerPageDecorator.get().setTheme(new ThemeSelection(new DraculaLightTheme(), new DraculaTheme()));
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.getOptions().setJavaScriptEnabled(false);
            HtmlPage page = wc.goTo("");
            String json = normalize(page.getElementById("theme-manager-theme").getTextContent());
            assertThat(json, containsString("\"light\":\"dracula-alucard\""));
            assertThat(json, containsString("\"dark\":\"dracula\""));
            assertThat(
                    page.getWebResponse().getContentAsString(),
                    containsString("theme-dracula/dracula.css?v=" + AbstractDraculaTheme.cssVersion()));
        }
    }

    private static String stylesheet(JenkinsRule j) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            Page page = wc.goTo("theme-dracula/dracula.css", "text/css");
            return page.getWebResponse().getContentAsString();
        }
    }

    private static String selectors(String key) {
        return "[data-theme=" + key + "], .app-theme-picker__picker[data-theme=" + key + "]";
    }

    /** A rule of the stylesheet: the selector list or at-rule, and the text between its braces. */
    private record Rule(String prelude, String body) {}

    /** Top-level rules of {@code css}, without comments. */
    private static List<Rule> rules(String css) {
        String text = css.replaceAll("(?s)/\\*.*?\\*/", "");
        List<Rule> rules = new ArrayList<>();
        int depth = 0;
        int start = 0;
        int open = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '{' && depth++ == 0) {
                open = i;
            } else if (text.charAt(i) == '}' && --depth == 0) {
                rules.add(new Rule(normalize(text.substring(start, open)), text.substring(open + 1, i)));
                start = i + 1;
            }
        }
        assertThat("unbalanced braces", depth, is(0));
        return rules;
    }

    private static String normalize(String declarations) {
        return declarations.replaceAll("\\s+", " ").trim();
    }

    private static Set<String> properties(String declarations) {
        Set<String> names = new TreeSet<>();
        Matcher m = Pattern.compile("(?m)^\\s*([a-z-]+)\\s*:").matcher(declarations);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }
}
