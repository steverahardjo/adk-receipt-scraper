package sjrah.saku.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Corner radii from `design/design-system.md`: soft, pocket-like, Material 3 expressive containers.
 *
 * Primary cards use [lg] (24dp), nested elements and icon tiles use [md] (16dp) or [sm] (12dp), and
 * buttons, chips and navigation indicators are fully rounded ([pill]).
 */
object SakuShapes {
    /** 12dp — inline tiles, source buttons, small containers. */
    val sm = RoundedCornerShape(12.dp)

    /** 16dp — inputs, nested cards, icon tiles. */
    val md = RoundedCornerShape(16.dp)

    /** 24dp — primary cards and sheets. */
    val lg = RoundedCornerShape(24.dp)

    /** 28dp — overlays and the top of elevated sheets. */
    val xl = RoundedCornerShape(28.dp)

    /** Fully rounded — buttons, chips, badges, drag handles. */
    val pill = RoundedCornerShape(percent = 50)
}

/** Material 3 shape slots mapped onto the Saku scale. */
val SakuMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = SakuShapes.sm,
    medium = SakuShapes.md,
    large = SakuShapes.lg,
    extraLarge = SakuShapes.xl,
)
