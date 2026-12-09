package org.umn.lensspent.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import org.umn.lensspent.R

/**
 * The artwork on the welcome page.
 *
 * `ContentScale.Crop` in the same 164dp slot the drawn version occupied: the illustration is 2.13:1
 * and the slot is roughly 2:1, so cropping trims a sliver off the edges rather than letterboxing the
 * phone into a band with gaps above and below it.
 */
@Composable
internal fun ReceiptArtwork(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.receipt_banner),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}
