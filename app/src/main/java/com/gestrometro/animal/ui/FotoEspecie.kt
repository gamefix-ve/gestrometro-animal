package com.gestrometro.animal.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Foto referencial de la especie (res/drawable-nodpi/especie_<id>.jpg, incluida en el APK
 * durante el build). Si esa foto no existe, se muestra el emoji como respaldo.
 */
@Composable
fun FotoEspecie(
    especieId: String?,
    emoji: String,
    modifier: Modifier = Modifier,
    tamanoEmoji: TextUnit = 28.sp
) {
    val contexto = LocalContext.current
    val recurso = remember(especieId) {
        if (especieId == null) 0
        else contexto.resources.getIdentifier("especie_$especieId", "drawable", contexto.packageName)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (recurso != 0) {
            Image(
                painter = painterResource(recurso),
                contentDescription = "Foto referencial",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(emoji, fontSize = tamanoEmoji)
        }
    }
}
