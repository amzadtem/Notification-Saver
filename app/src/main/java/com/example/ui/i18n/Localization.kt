package com.example.ui.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    BANGLA("bn");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

val LocalAppResources = staticCompositionLocalOf<Resources> {
    error("LocalAppResources not provided")
}

val LocalAppLocale = staticCompositionLocalOf<Locale> {
    Locale.ENGLISH
}

fun createLocalizedResources(context: Context, language: AppLanguage): Resources {
    val locale = Locale.forLanguageTag(language.code)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return context.createConfigurationContext(config).resources
}

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val locale = remember(language) { Locale.forLanguageTag(language.code) }
    val localizedResources = remember(context, language) {
        createLocalizedResources(context, language)
    }
    CompositionLocalProvider(
        LocalAppResources provides localizedResources,
        LocalAppLocale provides locale,
        content = content,
    )
}

@Composable
fun appString(@StringRes id: Int): String = LocalAppResources.current.getString(id)

@Composable
fun appString(@StringRes id: Int, vararg formatArgs: Any): String =
    LocalAppResources.current.getString(id, *formatArgs)
