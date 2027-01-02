-dontobfuscate

# Injekt reads the injected type from the generic superclass of its type tokens
-keepattributes Signature
-keep,allowshrinking class * extends uy.kohesive.injekt.api.FullTypeReference

# Keep common dependencies used in extensions
-keep,allowoptimization class androidx.preference.** { public protected *; }
-keep,allowoptimization class android.content.** { *; }
-keep,allowoptimization class uy.kohesive.injekt.** { public protected *; }
-keep,allowoptimization class android.test.base.** { *; }
-keep,allowoptimization class kotlin.** { public protected *; }
-keep,allowoptimization class kotlinx.coroutines.** { public protected *; }
-keep,allowoptimization class kotlinx.serialization.** { public protected *; }
-keep,allowoptimization class okhttp3.** { public protected *; }
-keep,allowoptimization class okio.** { public protected *; }
-keep,allowoptimization class org.jsoup.** { public protected *; }
-keep,allowoptimization class rx.** { public protected *; }
-keep,allowoptimization class app.cash.quickjs.** { public protected *; }
-keep,allowoptimization class uy.kohesive.injekt.** { public protected *; }
-keep,allowoptimization class com.squareup.zstd.** { public protected *; }
-keep,allowoptimization class is.xyz.mpv.** { *; }
-keep,allowoptimization class com.arthenica.** { public protected *; }
-keep,allowoptimization class eu.kanade.tachiyomi.torrentutils.** { public protected *; }
-keepclassmembers class * implements java.io.Serializable {
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Provided by the OEM at runtime when supported
-dontwarn androidx.window.extensions.**
-dontwarn androidx.window.sidecar.**

##---------------Begin: proguard configuration for RxJava 1.x  ----------
-dontwarn sun.misc.**

-keepclassmembers class rx.internal.util.unsafe.*ArrayQueue*Field* {
   long producerIndex;
   long consumerIndex;
}

-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueProducerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode producerNode;
}

-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueConsumerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode consumerNode;
}

-dontnote rx.internal.util.PlatformDependent
##---------------End: proguard configuration for RxJava 1.x  ----------

##---------------Begin: proguard configuration for okhttp  ----------
-keepclasseswithmembers class okhttp3.MultipartBody$Builder { *; }
##---------------End: proguard configuration for okhttp  ----------

##---------------Begin: proguard configuration for kotlinx.serialization  ----------
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.** # core serialization annotations

# kotlinx-serialization-json specific. Add this if you have java.lang.NoClassDefFoundError kotlinx.serialization.json.JsonObjectSerializer
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class eu.kanade.**$$serializer { *; }
-keepclassmembers class eu.kanade.** {
    *** Companion;
}
-keepclasseswithmembers class eu.kanade.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep class kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.** {
    <methods>;
}
##---------------End: proguard configuration for kotlinx.serialization  ----------

# XmlUtil
-keep public enum nl.adaptivity.xmlutil.EventType { *; }
# Firebase
-keep class com.google.firebase.installations.** { *; }
-keep interface com.google.firebase.installations.** { *; }

# Suggested rules
-dontwarn javax.naming.InvalidNameException
-dontwarn javax.naming.NamingException
-dontwarn javax.naming.directory.Attribute
-dontwarn javax.naming.directory.Attributes
-dontwarn javax.naming.ldap.LdapName
-dontwarn javax.naming.ldap.Rdn
-dontwarn org.ietf.jgss.GSSContext
-dontwarn org.ietf.jgss.GSSCredential
-dontwarn org.ietf.jgss.GSSException
-dontwarn org.ietf.jgss.GSSManager
-dontwarn org.ietf.jgss.GSSName
-dontwarn org.ietf.jgss.Oid

# Optional OEM WindowManager extension APIs accessed reflectively by androidx.window
-dontwarn androidx.window.extensions.**
-dontwarn androidx.window.sidecar.**

# Apache Commons Compress
-keep class * extends org.apache.commons.compress.archivers.zip.ZipExtraField { <init>(); }

# KotlinX Datetime
-keep,allowoptimization class kotlinx.datetime.** { public protected *; }

# Methods called by Shizuku only
-keepclassmembers class mihon.app.shizuku.ShellInterface {
    public <init>();
    public void destroy();
}

##---------------Begin: Cloudstream extensions  ----------
# They are code the app loads from files, so nothing in here shows what they use
-keep class com.lagradost.** { *; }

# Reads and writes the classes of the extensions by reflection, steered by annotations
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault, EnclosingMethod
-keep class com.fasterxml.jackson.** { *; }
-dontwarn java.beans.**
-dontwarn org.w3c.dom.bootstrap.**

# Runs the scripts of websites. Finds its own parts by name
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-dontwarn org.schabi.newpipe.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn com.google.re2j.**

# What the extensions of the known repositories use of the libraries the app has anyway
-keep class androidx.activity.compose.BackHandlerKt { public protected *; }
-keep class androidx.appcompat.app.AppCompatActivity { public protected *; }
-keep class androidx.appcompat.app.AppCompatDialog { public protected *; }
-keep class androidx.core.graphics.Insets { public protected *; }
-keep class androidx.core.view.ViewCompat { public protected *; }
-keep class androidx.core.view.WindowInsetsCompat { public protected *; }
-keep class androidx.core.view.WindowInsetsCompat$Type { public protected *; }
-keep class androidx.fragment.app.DialogFragment { public protected *; }
-keep class androidx.fragment.app.FragmentActivity { public protected *; }
-keep class androidx.fragment.app.FragmentManager { public protected *; }
-keep class androidx.fragment.app.FragmentTransaction { public protected *; }
-keep class androidx.lifecycle.Lifecycle { public protected *; }
-keep class androidx.lifecycle.Lifecycle$Event { public protected *; }
-keep class com.fleeksoft.ksoup.Ksoup { public protected *; }
-keep class com.fleeksoft.ksoup.nodes.Document { public protected *; }
-keep class com.fleeksoft.ksoup.nodes.Element { public protected *; }
-keep class com.fleeksoft.ksoup.select.Elements { public protected *; }
-keep class com.google.android.material.R$id { public protected *; }
-keep class com.google.android.material.bottomsheet.BottomSheetBehavior { public protected *; }
-keep class com.google.android.material.bottomsheet.BottomSheetDialog { public protected *; }
-keep class com.google.android.material.bottomsheet.BottomSheetDialogFragment { public protected *; }
-keep class com.google.gson.Gson { public protected *; }
-keep class com.google.gson.JsonArray { public protected *; }
-keep class com.google.gson.JsonElement { public protected *; }
-keep class com.google.gson.JsonObject { public protected *; }
-keep class com.google.gson.JsonParser { public protected *; }
-keep class com.google.gson.reflect.TypeToken { public protected *; }
-keep class io.ktor.http.CodecsKt { public protected *; }
-keep class io.ktor.http.URLProtocol { public protected *; }
-keep class io.ktor.http.URLUtilsKt { public protected *; }
-keep class io.ktor.http.Url { public protected *; }

# For their settings pages
-keep,allowoptimization class androidx.compose.animation.AnimatedVisibilityKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.BackgroundKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.BorderKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.BorderStrokeKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.ClickableKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.ScrollKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.interaction.InteractionSourceKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.interaction.MutableInteractionSource { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.Arrangement { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.BoxKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.BoxScopeInstance { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.ColumnKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.ColumnScopeInstance { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.PaddingKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.RowKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.RowScope { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.RowScopeInstance { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.SizeKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.layout.SpacerKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.shape.RoundedCornerShapeKt { public protected *; }
-keep,allowoptimization class androidx.compose.foundation.text.KeyboardOptions { public protected *; }
-keep,allowoptimization class androidx.compose.material3.AndroidAlertDialog_androidKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.ButtonDefaults { public protected *; }
-keep,allowoptimization class androidx.compose.material3.ButtonKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.CheckboxDefaults { public protected *; }
-keep,allowoptimization class androidx.compose.material3.CheckboxKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.ColorSchemeKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.IconKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.MaterialTheme { public protected *; }
-keep,allowoptimization class androidx.compose.material3.MaterialThemeKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.OutlinedTextFieldKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.RadioButtonDefaults { public protected *; }
-keep,allowoptimization class androidx.compose.material3.RadioButtonKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.SliderKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.SwitchDefaults { public protected *; }
-keep,allowoptimization class androidx.compose.material3.SwitchKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.TextKt { public protected *; }
-keep,allowoptimization class androidx.compose.material3.Typography { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.ComposablesKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.Composer { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.Composer$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.ComposerKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.CompositionLocalKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.EffectsKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.MutableState { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.ProduceStateScope { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.ProvidableCompositionLocal { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.ProvidedValue { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.RecomposeScopeImplKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.ScopeUpdateScope { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.SnapshotStateKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.State { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.Updater { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.internal.ComposableLambdaKt { public protected *; }
-keep,allowoptimization class androidx.compose.runtime.snapshots.SnapshotStateList { public protected *; }
-keep,allowoptimization class androidx.compose.ui.Alignment { public protected *; }
-keep,allowoptimization class androidx.compose.ui.Alignment$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.ComposedModifierKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.Modifier { public protected *; }
-keep,allowoptimization class androidx.compose.ui.draw.ClipKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.focus.FocusChangedModifierKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.focus.FocusDirection { public protected *; }
-keep,allowoptimization class androidx.compose.ui.focus.FocusDirection$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.focus.FocusManager { public protected *; }
-keep,allowoptimization class androidx.compose.ui.focus.FocusState { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.Color { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.Color$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.ColorKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.SolidColor { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.StrokeCap { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.StrokeCap$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.StrokeJoin { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.StrokeJoin$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.vector.ImageVector$Builder { public protected *; }
-keep,allowoptimization class androidx.compose.ui.graphics.vector.PathParser { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.Key { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.Key$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.KeyEvent { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.KeyEventType { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.KeyEventType$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.KeyEvent_androidKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.input.key.KeyInputModifierKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.node.ComposeUiNode { public protected *; }
-keep,allowoptimization class androidx.compose.ui.node.ComposeUiNode$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.platform.ComposeView { public protected *; }
-keep,allowoptimization class androidx.compose.ui.platform.CompositionLocalsKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.platform.SoftwareKeyboardController { public protected *; }
-keep,allowoptimization class androidx.compose.ui.platform.ViewCompositionStrategy$DisposeOnViewTreeLifecycleDestroyed { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.font.FontWeight { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.font.FontWeight$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.input.KeyboardType { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.input.KeyboardType$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.input.PasswordVisualTransformation { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.input.VisualTransformation { public protected *; }
-keep,allowoptimization class androidx.compose.ui.text.input.VisualTransformation$Companion { public protected *; }
-keep,allowoptimization class androidx.compose.ui.unit.Dp { public protected *; }
-keep,allowoptimization class androidx.compose.ui.unit.TextUnitKt { public protected *; }
-keep,allowoptimization class androidx.compose.ui.viewinterop.AndroidView_androidKt { public protected *; }
##---------------End: Cloudstream extensions  ----------
