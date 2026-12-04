package id.siagasatwa.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.ui.R
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPeach
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

enum class Animal(@DrawableRes val res: Int, val tint: Color) {
    ELEPHANT(R.drawable.ill_elephant, TintLime),
    TIGER(R.drawable.ill_tiger, TintPink),
    MONKEY(R.drawable.ill_monkey, TintPeach),
    HORNBILL(R.drawable.ill_hornbill, TintSage),
    SNAKE(R.drawable.ill_snake, TintSage),
}

fun AnimalGroup?.toAnimal(): Animal = when (this) {
    AnimalGroup.LARGE_MAMMAL, null -> Animal.ELEPHANT
    AnimalGroup.CARNIVORE -> Animal.TIGER
    AnimalGroup.PRIMATE -> Animal.MONKEY
    AnimalGroup.REPTILE_OTHER -> Animal.SNAKE
}

fun AnimalGroup?.tint(): Color = toAnimal().tint

/** Ilustrasi untuk layar status (terkirim, SOS, daftar kosong). */
enum class StatusArt(@DrawableRes val res: Int) {
    SENT(R.drawable.ill_sent),
    SOS(R.drawable.ill_sos),
    EMPTY(R.drawable.ill_empty),
}

@Composable
fun StatusIllustration(art: StatusArt, modifier: Modifier = Modifier) {
    Image(painter = painterResource(art.res), contentDescription = null, modifier = modifier)
}

@Composable
fun AnimalIllustration(animal: Animal, modifier: Modifier = Modifier) {
    Image(painter = painterResource(animal.res), contentDescription = null, modifier = modifier)
}
