package com.termux.shared.termux.settings.preferences;

/*
 * Version: v0.18.0
 *
 * Changelog
 *
 * - 0.1.0 (2021-03-12)
 *      - Initial Release.
 *
 * - 0.2.0 (2021-03-13)
 *      - Added `KEY_LOG_LEVEL` and `KEY_TERMINAL_VIEW_LOGGING_ENABLED`.
 *
 * - 0.3.0 (2021-03-16)
 *      - Changed to per app scoping of variables so that the same file can store all constants of
 *          Termux app and its plugins. This will allow {@link com.termux.app.TermuxSettings} to
 *          manage preferences of plugins as well if they don't have launcher activity themselves
 *          and also allow plugin apps to make changes to preferences from background.
 *      - Added following to `TERMUX_TASKER_APP`:
 *           `KEY_LOG_LEVEL`.
 *
 * - 0.4.0 (2021-03-13)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_PLUGIN_ERROR_NOTIFICATIONS_ENABLED` and `DEFAULT_VALUE_PLUGIN_ERROR_NOTIFICATIONS_ENABLED`.
 *
 * - 0.5.0 (2021-03-24)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_LAST_NOTIFICATION_ID` and `DEFAULT_VALUE_KEY_LAST_NOTIFICATION_ID`.
 *
 * - 0.6.0 (2021-03-24)
 *      - Change `DEFAULT_VALUE_KEEP_SCREEN_ON` value to `false` in `TERMUX_APP`.
 *
 * - 0.7.0 (2021-03-27)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_SOFT_KEYBOARD_ENABLED` and `DEFAULT_VALUE_KEY_SOFT_KEYBOARD_ENABLED`.
 *
 * - 0.8.0 (2021-04-06)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_CRASH_REPORT_NOTIFICATIONS_ENABLED` and `DEFAULT_VALUE_CRASH_REPORT_NOTIFICATIONS_ENABLED`.
 *
 * - 0.9.0 (2021-04-07)
 *      - Updated javadocs.
 *
 * - 0.10.0 (2021-05-12)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE` and `DEFAULT_VALUE_KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE`.
 *
 * - 0.11.0 (2021-07-08)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_DISABLE_TERMINAL_MARGIN_ADJUSTMENT`.
 *
 * - 0.12.0 (2021-08-27)
 *      - Added `TERMUX_API_APP.KEY_LOG_LEVEL`, `TERMUX_BOOT_APP.KEY_LOG_LEVEL`,
 *          `TERMUX_FLOAT_APP.KEY_LOG_LEVEL`, `TERMUX_STYLING_APP.KEY_LOG_LEVEL`,
 *          `TERMUX_Widget_APP.KEY_LOG_LEVEL`.
 *
 * - 0.13.0 (2021-09-02)
 *      - Added following to `TERMUX_FLOAT_APP`:
 *          `KEY_WINDOW_X`, `KEY_WINDOW_Y`, `KEY_WINDOW_WIDTH`, `KEY_WINDOW_HEIGHT`, `KEY_FONTSIZE`,
 *          `KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED`.
 *
 * - 0.14.0 (2021-09-04)
 *      - Added `TERMUX_WIDGET_APP.KEY_TOKEN`.
 *
 * - 0.15.0 (2021-09-05)
 *      - Added following to `TERMUX_TASKER_APP`:
 *          `KEY_LAST_PENDING_INTENT_REQUEST_CODE` and `DEFAULT_VALUE_KEY_LAST_PENDING_INTENT_REQUEST_CODE`.
 *
 * - 0.16.0 (2022-06-11)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_APP_SHELL_NUMBER_SINCE_BOOT` and `KEY_TERMINAL_SESSION_NUMBER_SINCE_BOOT`.
 *
 * - 0.17.0 (2026-09-23)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_FORCE_60HZ` and `DEFAULT_VALUE_FORCE_60HZ`.
 *
 * - 0.18.0 (2026-09-23)
 *      - Added following to `TERMUX_APP`:
 *          `KEY_HARDWARE_DEFAULTS_SEEDED`, `KEY_SEEDED_TERMINAL_TRANSCRIPT_ROWS` and
 *          `KEY_SEEDED_TERMINAL_CURSOR_BLINK_RATE` (with their `DEFAULT_VALUE_*` constants).
 */

import com.termux.shared.shell.command.ExecutionCommand;
import com.termux.shared.termux.TermuxConstants;

/**
 * A class that defines shared constants of the SharedPreferences used by Termux app and its plugins.
 * This class will be hosted by termux-shared lib and should be imported by other termux plugin
 * apps as is instead of copying constants to random classes. The 3rd party apps can also import
 * it for interacting with termux apps. If changes are made to this file, increment the version number
 * and add an entry in the Changelog section above.
 */
public final class TermuxPreferenceConstants {

    /**
     * Termux app constants.
     */
    public static final class TERMUX_APP {

        /**
         * Defines the key for whether terminal view margin adjustment that is done to prevent soft
         * keyboard from covering bottom part of terminal view on some devices is enabled or not.
         * Margin adjustment may cause screen flickering on some devices and so should be disabled.
         */
        public static final String KEY_TERMINAL_MARGIN_ADJUSTMENT =  "terminal_margin_adjustment";
        public static final boolean DEFAULT_TERMINAL_MARGIN_ADJUSTMENT = true;


        /**
         * Defines the key for whether to show terminal toolbar containing extra keys and text input field.
         */
        public static final String KEY_SHOW_TERMINAL_TOOLBAR = "show_extra_keys";
        public static final boolean DEFAULT_VALUE_SHOW_TERMINAL_TOOLBAR = true;


        /**
         * Defines the key for whether the soft keyboard will be enabled, for cases where users want
         * to use a hardware keyboard instead.
         */
        public static final String KEY_SOFT_KEYBOARD_ENABLED = "soft_keyboard_enabled";
        public static final boolean DEFAULT_VALUE_KEY_SOFT_KEYBOARD_ENABLED = true;

        /**
         * Defines the key for whether the soft keyboard will be enabled only if no hardware keyboard
         * attached, for cases where users want to use a hardware keyboard instead.
         */
        public static final String KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE = "soft_keyboard_enabled_only_if_no_hardware";
        public static final boolean DEFAULT_VALUE_KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE = false;


        /**
         * Defines the key for whether to always keep screen on.
         */
        public static final String KEY_KEEP_SCREEN_ON = "screen_always_on";
        public static final boolean DEFAULT_VALUE_KEEP_SCREEN_ON = false;


        /**
         * Defines the key for whether the user accepted the first Debian rootfs download.
         * Once accepted the consent intro is not shown again (spec 028).
         */
        public static final String KEY_DEBIAN_INSTALL_CONSENT_ACCEPTED = "debian_install_consent_accepted";
        public static final boolean DEFAULT_VALUE_DEBIAN_INSTALL_CONSENT_ACCEPTED = false;

        /**
         * Defines the key for whether Debian rootfs downloads are restricted to Wi-Fi (spec 028).
         */
        public static final String KEY_DEBIAN_INSTALL_WIFI_ONLY = "debian_install_wifi_only";
        public static final boolean DEFAULT_VALUE_DEBIAN_INSTALL_WIFI_ONLY = false;


        /**
         * Defines the key for font size of termux terminal view.
         */
        public static final String KEY_FONTSIZE = "fontsize";


        /**
         * Defines the identifier of the terminal font. The empty string selects the default
         * monospace font, {@code "fonts/<name>.ttf"} selects a font bundled in the app assets,
         * and {@code "custom"} selects {@code ~/.termux/font.ttf} (custom font).
         */
        public static final String KEY_TERMINAL_FONT = "terminal_font";
        public static final String DEFAULT_VALUE_TERMINAL_FONT = "";


        /**
         * Defines the key for whether OpenType ligature shaping is enabled in the terminal renderer.
         */
        public static final String KEY_TERMINAL_FONT_LIGATURES = "terminal_font_ligatures";
        public static final boolean DEFAULT_VALUE_TERMINAL_FONT_LIGATURES = true;


        /**
         * Defines the key for current termux terminal session.
         */
        public static final String KEY_CURRENT_SESSION = "current_session";


        /**
         * Defines the key for current log level.
         */
        public static final String KEY_LOG_LEVEL = "log_level";


        /**
         * Defines the key for whether to use a custom terminal color scheme loaded from the
         * {@code colors.properties} file (Termux styling format, supports 24-bit colors).
         */
        public static final String KEY_USE_CUSTOM_COLOR_SCHEME = "use_custom_color_scheme";
        public static final boolean DEFAULT_VALUE_USE_CUSTOM_COLOR_SCHEME = false;


        /**
         * Defines the key for the selected app theme id (spec 037). The default keeps the
         * existing Material 3 Expressive + dynamic color behaviour.
         */
        public static final String KEY_APP_THEME = "app_theme_id";
        public static final String DEFAULT_VALUE_APP_THEME = "md3_expressive";


        /**
         * Defines the key for whether the experimental native Compose Canvas terminal renderer
         * is enabled. When disabled (default) the legacy {@code TerminalView} is used.
         */
        public static final String KEY_NATIVE_COMPOSE_RENDERER = "native_compose_renderer";
        public static final boolean DEFAULT_VALUE_NATIVE_COMPOSE_RENDERER = false;


        /**
         * Defines the key for whether OSC 8 hyperlinks (underlined cells that open on tap)
         * are enabled. Default on; acts as an experimental kill-switch.
         */
        public static final String KEY_TERMINAL_HYPERLINKS = "terminal_hyperlinks";
        public static final boolean DEFAULT_VALUE_TERMINAL_HYPERLINKS = true;
        public static final String KEY_TERMINAL_IMAGES = "terminal_images";
        public static final boolean DEFAULT_VALUE_TERMINAL_IMAGES = true;

        /**
         * Defines the key for whether terminal and More-menu links open in a custom
         * tab of the system browser (spec 025). Default on; "off" keeps the previous
         * system ACTION_VIEW behavior.
         */
        public static final String KEY_LINKS_INTERNAL_BROWSER = "links_internal_browser";
        public static final boolean DEFAULT_VALUE_LINKS_INTERNAL_BROWSER = true;


        /**
         * Defines the key for whether the display is locked to 60 Hz (battery saving)
         * instead of being switched to the maximum supported refresh rate at the
         * current resolution.
         */
        public static final String KEY_FORCE_60HZ = "force_60hz";
        public static final boolean DEFAULT_VALUE_FORCE_60HZ = false;


        /**
         * Defines the key marking that device-tier defaults were already evaluated for this
         * install by the hardware defaults seeder (written once, fresh and existing installs).
         */
        public static final String KEY_HARDWARE_DEFAULTS_SEEDED = "hardware_defaults_seeded";
        public static final boolean DEFAULT_VALUE_HARDWARE_DEFAULTS_SEEDED = false;

        /**
         * Defines the seeded fallback default for the {@code terminal-transcript-rows}
         * property, used when the key is absent from {@code termux.properties}. The value
         * {@code -1} means "not seeded" (existing installs keep the compiled-in default).
         */
        public static final String KEY_SEEDED_TERMINAL_TRANSCRIPT_ROWS = "seeded_terminal_transcript_rows";
        public static final int DEFAULT_VALUE_SEEDED_TERMINAL_TRANSCRIPT_ROWS = -1;

        /**
         * Defines the seeded fallback default for the {@code terminal-cursor-blink-rate}
         * property (milliseconds; {@code 0} disables blinking), used when the key is absent
         * from {@code termux.properties}. The value {@code -1} means "not seeded".
         */
        public static final String KEY_SEEDED_TERMINAL_CURSOR_BLINK_RATE = "seeded_terminal_cursor_blink_rate";
        public static final int DEFAULT_VALUE_SEEDED_TERMINAL_CURSOR_BLINK_RATE = -1;


        /**
         * Defines the key for the persisted GPU acceleration pipeline solution (spec 011). The
         * stored value is the name of a
         * {@link com.termux.shared.termux.proot.GpuDetectionLibrary.Solution} constant;
         * missing or unknown values are read as {@code NONE} by
         * {@link TermuxAppSharedPreferences#getGpuSolution()}.
         */
        public static final String KEY_GPU_SOLUTION = "gpu_solution";
        public static final String DEFAULT_VALUE_GPU_SOLUTION = "NONE"; // Default: "NONE"

        /**
         * Defines the key for the llvmpipe multithreading lever (spec 012).
         * Stored as a boolean; missing is read as {@code true} (default on).
         */
        public static final String KEY_LLVMPIPE_THREADS_ENABLED = TermuxConstants.KEY_LLVMPIPE_THREADS_ENABLED;
        public static final boolean DEFAULT_VALUE_LLVMPIPE_THREADS_ENABLED = true;

        /**
         * Defines the key for the llvmpipe thread count (spec 012).
         * Stored as an integer; missing is read as {@code 8} (default 8).
         */
        public static final String KEY_LLVMPIPE_THREADS_COUNT = TermuxConstants.KEY_LLVMPIPE_THREADS_COUNT;
        public static final int DEFAULT_VALUE_LLVMPIPE_THREADS_COUNT = 8;

        /**
         * Defines the key for last used notification id.
         */
        public static final String KEY_LAST_NOTIFICATION_ID = "last_notification_id";
        public static final int DEFAULT_VALUE_KEY_LAST_NOTIFICATION_ID = 0;

        /**
         * The {@link ExecutionCommand.Runner#APP_SHELL} number after termux app process since boot.
         */
        public static final String KEY_APP_SHELL_NUMBER_SINCE_BOOT = "app_shell_number_since_boot";
        public static final int DEFAULT_VALUE_APP_SHELL_NUMBER_SINCE_BOOT = 0;

        /**
         * The {@link ExecutionCommand.Runner#TERMINAL_SESSION} number after termux app process since boot.
         */
        public static final String KEY_TERMINAL_SESSION_NUMBER_SINCE_BOOT = "terminal_session_number_since_boot";
        public static final int DEFAULT_VALUE_TERMINAL_SESSION_NUMBER_SINCE_BOOT = 0;


        /**
         * Defines the key for whether termux terminal view key logging is enabled or not
         */
        public static final String KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED = "terminal_view_key_logging_enabled";
        public static final boolean DEFAULT_VALUE_TERMINAL_VIEW_KEY_LOGGING_ENABLED = false;

        /**
         * Defines the key for whether flashes and notifications for plugin errors are enabled or not.
         */
        public static final String KEY_PLUGIN_ERROR_NOTIFICATIONS_ENABLED = "plugin_error_notifications_enabled";
        public static final boolean DEFAULT_VALUE_PLUGIN_ERROR_NOTIFICATIONS_ENABLED = true;

        /**
         * Defines the key for whether notifications for crash reports are enabled or not.
         */
        public static final String KEY_CRASH_REPORT_NOTIFICATIONS_ENABLED = "crash_report_notifications_enabled";
        public static final boolean DEFAULT_VALUE_CRASH_REPORT_NOTIFICATIONS_ENABLED = true;

    }



    /**
     * Terminal:API app constants.
     */
    public static final class TERMUX_API_APP {

        /**
         * Defines the key for current log level.
         */
        public static final String KEY_LOG_LEVEL = "log_level";


        /**
         * Defines the key for last used PendingIntent request code.
         */
        public static final String KEY_LAST_PENDING_INTENT_REQUEST_CODE = "last_pending_intent_request_code";
        public static final int DEFAULT_VALUE_KEY_LAST_PENDING_INTENT_REQUEST_CODE = 0;

    }



    /**
     * Terminal:Boot app constants.
     */
    public static final class TERMUX_BOOT_APP {

        /**
         * Defines the key for current log level.
         */
        public static final String KEY_LOG_LEVEL = "log_level";

    }



    /**
     * Terminal:Float app constants.
     */
    public static final class TERMUX_FLOAT_APP {

        /**
         * The float window x coordinate.
         */
        public static final String KEY_WINDOW_X = "window_x";

        /**
         * The float window y coordinate.
         */
        public static final String KEY_WINDOW_Y = "window_y";

        /**
         * The float window width.
         */
        public static final String KEY_WINDOW_WIDTH = "window_width";

        /**
         * The float window height.
         */
        public static final String KEY_WINDOW_HEIGHT = "window_height";

        /**
         * Defines the key for font size of termux terminal view.
         */
        public static final String KEY_FONTSIZE = "fontsize";

        /**
         * Defines the key for current log level.
         */
        public static final String KEY_LOG_LEVEL = "log_level";

        /**
         * Defines the key for whether termux terminal view key logging is enabled or not
         */
        public static final String KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED = "terminal_view_key_logging_enabled";
        public static final boolean DEFAULT_VALUE_TERMINAL_VIEW_KEY_LOGGING_ENABLED = false;

    }



    /**
     * Terminal:Tasker app constants.
     */
    public static final class TERMUX_TASKER_APP {

        /**
         * Defines the key for current log level.
         */
        public static final String KEY_LOG_LEVEL = "log_level";


        /**
         * Defines the key for last used PendingIntent request code.
         */
        public static final String KEY_LAST_PENDING_INTENT_REQUEST_CODE = "last_pending_intent_request_code";
        public static final int DEFAULT_VALUE_KEY_LAST_PENDING_INTENT_REQUEST_CODE = 0;

    }



    /**
     * Terminal:Widget app constants.
     */
    public static final class TERMUX_WIDGET_APP {

        /**
         * Defines the key for current log level.
         */
        public static final String KEY_LOG_LEVEL = "log_level";

        /**
         * Defines the key for current token for shortcuts.
         */
        public static final String KEY_TOKEN = "token";

    }

}
