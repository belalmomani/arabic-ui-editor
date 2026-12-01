package com.arabicuieditor.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arabicuieditor.R
import com.arabicuieditor.data.model.ClickAction
import com.arabicuieditor.data.model.DesignSystem
import com.arabicuieditor.data.model.ElementTree
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.data.model.PropertyKeys
import com.arabicuieditor.data.model.Tokens
import com.arabicuieditor.data.model.PressEffects
import com.arabicuieditor.data.model.ScreenTransitions
import com.arabicuieditor.data.model.prop
import com.arabicuieditor.data.model.boolProp
import com.arabicuieditor.data.model.pivotX
import com.arabicuieditor.data.model.pivotY
import com.arabicuieditor.data.model.intProp
import com.arabicuieditor.data.model.resolved
import com.arabicuieditor.data.script.ScriptEngine
import com.arabicuieditor.data.script.ScriptOverrides
import com.arabicuieditor.data.script.Steps
import com.arabicuieditor.ui.theme.Palette
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import com.arabicuieditor.ui.editor.canvas.ElementView
import com.arabicuieditor.ui.editor.canvas.LayoutEngine
import com.arabicuieditor.ui.editor.canvas.Prototype
import com.arabicuieditor.ui.editor.canvas.PrototypeState
import kotlin.math.min

/**
 * وضع المعاينة: يعرض الشاشة كما ستظهر (بلا مقابض أو تحديد) وينفّذ إجراءات النقر،
 * فيتحول التصميم إلى نموذج تفاعلي يُجرَّب بالانتقال بين الشاشات. لا يغيّر المشروع.
 */
@Composable
fun PrototypePlayer(
    project: Project,
    startScreenId: String,
    designSystem: DesignSystem,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nav by remember { mutableStateOf(PrototypeState(startScreenId)) }
    // حالة السكربتات: المتغيرات وتعديلات الخصائص بأسماء العناصر، والرسالة المؤقتة.
    var vars by remember { mutableStateOf<Map<String, Any>>(emptyMap()) }
    var overrides by remember { mutableStateOf<Map<String, Map<String, String>>>(emptyMap()) }
    var toast by remember { mutableStateOf<String?>(null) }
    val sounds = com.arabicuieditor.ui.common.rememberSoundPlayer()
    BackHandler(onBack = { if (nav.history.isEmpty()) onClose() else nav = nav.apply(ClickAction.Back, project.screens) })

    val screen = project.screens.firstOrNull { it.id == nav.current } ?: project.screens.firstOrNull()
    if (screen == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val effective = remember(screen, overrides, vars) {
        screen.copy(elements = ScriptOverrides.apply(screen.elements, overrides, vars))
    }
    var mirror by rememberSaveable { mutableStateOf(false) }
    val layout = remember(effective, mirror) {
        LayoutEngine.layout(effective).let { if (mirror) com.arabicuieditor.ui.editor.canvas.RtlMirror.mirror(it) else it }
    }
    val elements = remember(effective, designSystem, mirror) {
        ElementTree.flatten(effective.elements).map { it.resolved(designSystem) }
            .map { if (mirror) com.arabicuieditor.ui.editor.canvas.RtlMirror.flipText(it) else it }
            .associateBy { it.id }
    }
    // يطبّق إجراءً: السكربت يُشغَّل ثم تُطبَّق نتيجته (متغيرات، خصائص، انتقال، رجوع، رسالة).
    val context = androidx.compose.ui.platform.LocalContext.current
    fun perform(action: ClickAction) {
        if (action is ClickAction.External) {
            if (!ExternalActions.open(context, action)) toast = "تعذّر تنفيذ الإجراء: تحقق من القيمة أو من وجود تطبيق مناسب"
        } else if (action is ClickAction.Script || action is ClickAction.Blocks) {
            val code = if (action is ClickAction.Script) action.code else Steps.toJs((action as ClickAction.Blocks).steps)
            val out = ScriptEngine.run(code, vars, ScriptOverrides.baseProps(screen.elements), overrides)
            vars = out.vars
            overrides = out.overrides
            toast = out.error?.let { "خطأ في السكربت: $it" } ?: out.toast
            out.sounds.forEach { sounds.play(it) }
            if (out.back) nav = nav.apply(ClickAction.Back, project.screens)
            out.navigateTo?.let { target ->
                val dest = project.screens.firstOrNull { it.name == target || it.id == target }
                if (dest != null) nav = nav.apply(ClickAction.Navigate(dest.id), project.screens)
                else toast = "الشاشة غير موجودة: $target"
            }
        } else nav = nav.apply(action, project.screens)
    }
    // صوت دخول الشاشة (خاصية الشاشة «صوت الظهور»).
    LaunchedEffect(screen.id) { sounds.play(screen.prop(PropertyKeys.ENTER_SOUND)) }
    // صوت خروج الشاشة: عند مغادرتها (انتقال أو رجوع).
    val exitSound = screen.prop(PropertyKeys.EXIT_SOUND)
    androidx.compose.runtime.DisposableEffect(screen.id) { onDispose { sounds.play(exitSound) } }
    LaunchedEffect(toast) {
        if (toast != null) { kotlinx.coroutines.delay(2500); toast = null }
    }
    val density = LocalDensity.current.density
    // العنصر المضغوط الآن (لتأثير الضغط البصري).
    var pressedId by remember { mutableStateOf<String?>(null) }

    // خلفية فاتحة موحّدة؛ شريطا الحالة والتنقل خارج المحتوى فيبقى «إغلاق» قابلًا للضغط.
    Column(modifier.background(Palette.Background).statusBarsPadding().navigationBarsPadding().testTag("proto_player")) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose, modifier = Modifier.testTag("proto_close")) {
                Text(stringResource(R.string.proto_close), color = Palette.Primary)
            }
            TextButton(
                onClick = { nav = nav.apply(ClickAction.Back, project.screens) },
                enabled = nav.history.isNotEmpty(),
                modifier = Modifier.testTag("proto_back")
            ) { Text(stringResource(R.string.proto_back), color = if (nav.history.isNotEmpty()) Palette.Primary else Palette.TextSecondary) }
            if (com.arabicuieditor.data.model.Platforms.ofScreen(project, screen) == com.arabicuieditor.data.model.Platforms.WINDOWS) {
                TextButton(onClick = { mirror = !mirror }, modifier = Modifier.testTag("proto_rtl")) {
                    Text(stringResource(if (mirror) R.string.proto_ltr else R.string.proto_rtl), color = Palette.Primary)
                }
            }
            Text(
                screen.name,
                color = Palette.TextPrimary,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).testTag("proto_screen")
            )
        }
        // الشاشة المصمَّمة تُرسم يسار-يمين دائمًا (كمساحة التصميم)، وإلا انزاحت العناصر في واجهة RTL.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            val scale = min(maxWidth.value / screen.width, maxHeight.value / screen.height)
            // حركة ظهور الشاشة الجديدة (خاصية الشاشة)؛ الشاشة الأولى تظهر بلا حركة.
            val transKind = screen.prop(PropertyKeys.SCREEN_TRANSITION)
            val enter = remember(screen.id) {
                androidx.compose.animation.core.Animatable(
                    if (!ScreenTransitions.isAnimated(transKind) || (screen.id == startScreenId && nav.history.isEmpty())) 1f else 0f
                )
            }
            LaunchedEffect(screen.id) { enter.animateTo(1f, androidx.compose.animation.core.tween(280)) }
            Box(
                Modifier
                    .size((screen.width * scale).dp, (screen.height * scale).dp)
                    .graphicsLayer {
                        val t = enter.value
                        when (transKind) {
                            ScreenTransitions.FADE -> alpha = t
                            ScreenTransitions.SLIDE -> { alpha = t; translationX = (1f - t) * size.width / 3f }
                            ScreenTransitions.SCALE -> { alpha = t; scaleX = 0.9f + 0.1f * t; scaleY = 0.9f + 0.1f * t }
                            else -> {}
                        }
                    }
                    .clipToBounds()
                    .pointerInput(effective, layout, scale, vars, overrides) {
                        detectTapGestures(
                            onPress = { offset ->
                                pressedId = Prototype.topElementAt(effective, layout, offset.x / density / scale, offset.y / density / scale)
                                tryAwaitRelease()
                                pressedId = null
                            },
                            onLongPress = { offset ->
                                val x = offset.x / density / scale
                                val y = offset.y / density / scale
                                Prototype.soundAt(effective, layout, x, y, PropertyKeys.LONG_SOUND)?.let { sounds.play(it) }
                                perform(Prototype.actionAt(effective, layout, x, y, com.arabicuieditor.data.model.Interactions.TRIGGER_LONG_PRESS))
                            }
                        ) { offset ->
                            val x = offset.x / density / scale
                            val y = offset.y / density / scale
                            Prototype.soundAt(effective, layout, x, y)?.let { sounds.play(it) }
                            perform(Prototype.actionAt(effective, layout, x, y))
                        }
                    }
            ) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .size(screen.width.dp, screen.height.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .background(Color(designSystem.color(Tokens.BACKGROUND)))
                ) {
                    layout.paintOrder.forEach { id ->
                        val element = elements[id]
                        val rect = layout.frames[id]
                        if (element != null && rect != null && element.boolProp(PropertyKeys.VISIBLE)) {
                            key(id) {
                                val kind = if (pressedId == id) element.prop(PropertyKeys.PRESS_EFFECT) else PressEffects.NONE
                                val pressScale by animateFloatAsState(PressEffects.scaleOf(kind), label = "pressScale")
                                val pressAlpha by animateFloatAsState(PressEffects.alphaOf(kind), label = "pressAlpha")
                                ElementView(
                                    element = element,
                                    modifier = Modifier
                                        .absoluteOffset(rect.x.dp, rect.y.dp)
                                        .size(rect.w.dp, rect.h.dp)
                                        .graphicsLayer {
                                        transformOrigin = TransformOrigin(element.pivotX(), element.pivotY())
                                        rotationZ = element.intProp(PropertyKeys.ROTATION).toFloat()
                                    }
                                    .graphicsLayer {
                                        // القلب وتأثير الضغط حول المركز دائمًا.
                                        scaleX = (if (element.boolProp(PropertyKeys.FLIP_X)) -1f else 1f) * pressScale
                                        scaleY = (if (element.boolProp(PropertyKeys.FLIP_Y)) -1f else 1f) * pressScale
                                        alpha = pressAlpha
                                    }
                                        .clipToBounds()
                                )
                                // تظليل الضغط: طبقة ملونة فوق العنصر ما دام مضغوطًا.
                                val tint = if (pressedId == id) com.arabicuieditor.data.model.ElementState.pressTint(element) else null
                                if (tint != null) {
                                    androidx.compose.foundation.layout.Box(
                                        Modifier
                                            .absoluteOffset(rect.x.dp, rect.y.dp)
                                            .size(rect.w.dp, rect.h.dp)
                                            .graphicsLayer {
                                                transformOrigin = TransformOrigin(element.pivotX(), element.pivotY())
                                                rotationZ = element.intProp(PropertyKeys.ROTATION).toFloat()
                                            }
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(element.intProp(PropertyKeys.CORNER_RADIUS).dp))
                                            .background(Color(android.graphics.Color.parseColor(tint)))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        toast?.let {
            Text(
                it,
                color = Color.White,
                modifier = Modifier.fillMaxWidth().background(Color(0xFF333840)).padding(10.dp).testTag("proto_toast")
            )
        }
    }
}
