package io.jenkins.plugins.theme.dracula;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;

import hudson.ExtensionList;
import hudson.diagnosis.OldDataMonitor;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import io.jenkins.plugins.thememanager.ThemeSelection;
import io.jenkins.plugins.thememanager.ThemeUserProperty;
import java.nio.file.Files;
import jenkins.model.Jenkins;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;
import org.jvnet.hudson.test.recipes.LocalData;

@WithJenkins
class DraculaSystemThemeTest {

    @Test
    @LocalData
    void migratesInstanceSetting(JenkinsRule j) throws Exception {
        ThemeManagerPageDecorator decorator = ThemeManagerPageDecorator.get();
        ThemeSelection theme = decorator.getTheme();
        assertThat(theme.getLight(), instanceOf(DraculaLightTheme.class));
        assertThat(theme.getDark(), instanceOf(DraculaTheme.class));
        assertThat(theme.getDark(), not(instanceOf(DraculaSystemTheme.class)));
        assertThat(decorator.isDisableUserThemes(), is(true));

        String saved = Files.readString(j.jenkins
                .getRootDir()
                .toPath()
                .resolve("io.jenkins.plugins.thememanager.ThemeManagerPageDecorator.xml"));
        assertThat(saved, not(containsString("DraculaSystemTheme")));
        assertThat(ExtensionList.lookupSingleton(OldDataMonitor.class).getData().isEmpty(), is(true));
    }

    @Test
    void userSettingStillLoads(JenkinsRule j) {
        ThemeUserProperty property =
                (ThemeUserProperty) Jenkins.XSTREAM2.fromXML("<io.jenkins.plugins.thememanager.ThemeUserProperty>"
                        + "<theme class=\"io.jenkins.plugins.theme.dracula.DraculaSystemTheme\"/>"
                        + "</io.jenkins.plugins.thememanager.ThemeUserProperty>");
        ThemeSelection theme = property.getTheme();
        DraculaTheme.DescriptorImpl dracula = ExtensionList.lookupSingleton(DraculaTheme.DescriptorImpl.class);
        assertThat(theme.getLight().getDescriptor(), sameInstance(dracula));
        assertThat(theme.getDark().getDescriptor(), sameInstance(dracula));
    }

    @Test
    void rendersAsDracula(JenkinsRule j) throws Exception {
        ThemeManagerPageDecorator.get().setTheme(ThemeSelection.of(new DraculaSystemTheme()));
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.getOptions().setJavaScriptEnabled(false);
            HtmlPage page = wc.goTo("");
            String json = page.getElementById("theme-manager-theme").getTextContent();
            assertThat(json, containsString("\"light\":\"dracula\""));
            assertThat(json, containsString("\"dark\":\"dracula\""));
        }
    }

    @Test
    void savingAppearanceReplacesIt(JenkinsRule j) throws Exception {
        ThemeManagerPageDecorator.get().setTheme(ThemeSelection.of(new DraculaSystemTheme()));
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.goTo("manage/appearance/");
            j.submit(page.getFormByName("config"));
        }
        ThemeSelection theme = ThemeManagerPageDecorator.get().getTheme();
        assertThat(theme.getLight(), instanceOf(DraculaTheme.class));
        assertThat(theme.getLight(), not(instanceOf(DraculaSystemTheme.class)));
        assertThat(theme.getDark(), not(instanceOf(DraculaSystemTheme.class)));
    }
}
