package io.jenkins.plugins.theme.dracula;

import hudson.ExtensionList;
import hudson.init.InitMilestone;
import hudson.init.Initializer;
import io.jenkins.plugins.thememanager.ThemeManagerFactory;
import io.jenkins.plugins.thememanager.ThemeManagerFactoryDescriptor;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import io.jenkins.plugins.thememanager.ThemeSelection;
import java.util.logging.Logger;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * Dracula (System) from earlier releases, kept so that settings saved with it still load.
 *
 * <p>Theme Manager now selects a separate light and dark theme, so this variant is no longer offered.
 * It has no descriptor of its own and renders as Dracula. At startup the instance setting is
 * converted to Dracula (Alucard) for light mode and Dracula for dark mode.
 *
 * @deprecated select {@link DraculaLightTheme} for light mode and {@link DraculaTheme} for dark mode
 */
@Deprecated
@Restricted(NoExternalUse.class)
public class DraculaSystemTheme extends DraculaTheme {

    private static final Logger LOGGER = Logger.getLogger(DraculaSystemTheme.class.getName());

    @Override
    public ThemeManagerFactoryDescriptor getDescriptor() {
        return ExtensionList.lookupSingleton(DraculaTheme.DescriptorImpl.class);
    }

    @Initializer(after = InitMilestone.SYSTEM_CONFIG_ADAPTED)
    public static void migrate() {
        ThemeManagerPageDecorator decorator = ThemeManagerPageDecorator.get();
        ThemeSelection selection = decorator.getTheme();
        ThemeManagerFactory light = selection.getLight();
        ThemeManagerFactory dark = selection.getDark();
        if (!(light instanceof DraculaSystemTheme) && !(dark instanceof DraculaSystemTheme)) {
            return;
        }
        decorator.setTheme(new ThemeSelection(
                light instanceof DraculaSystemTheme ? new DraculaLightTheme() : light,
                dark instanceof DraculaSystemTheme ? new DraculaTheme() : dark));
        decorator.save();
        LOGGER.info("Replaced Dracula (System) with Dracula (Alucard) for light mode and Dracula for dark mode");
    }
}
