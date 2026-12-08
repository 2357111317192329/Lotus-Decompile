package com.xiaohe66.mc.meteor.lotus.modules.i18n;

import meteordevelopment.meteorclient.settings.Setting;

record SettingTranslationEntry(Setting<?> setting, String title, String description, String titleKey, String descriptionKey) {
}
