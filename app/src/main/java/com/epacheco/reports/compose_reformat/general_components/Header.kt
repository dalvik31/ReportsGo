package com.epacheco.reports.compose_reformat.general_components


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Header(
    modifier: Modifier = Modifier,
    text: String? = null,
    textColor: Color = MaterialTheme.colorScheme.onPrimary,
    backgroundToolbar: Color = MaterialTheme.colorScheme.background,
    leftImageVector: ImageVector = Icons.Filled.ArrowBackIosNew,
    onLeftIconClicked: (() -> Unit)? = null,
    tintImageLeft: Color = MaterialTheme.colorScheme.surface,
    onRightIconClicked: (() -> Unit)? = null,
    rightImageVector: ImageVector = Icons.Filled.Clear,
    tintImageRight: Color = MaterialTheme.colorScheme.surface,
    rightIconSecondImageVector: ImageVector? = null,
    onRightIconSecondClicked: (() -> Unit)? = null,
    tintRightIconSecond: Color = MaterialTheme.colorScheme.surface,
    lottieAnimation: Boolean = false,

    ) {

    var lottieComposition: LottieComposition? = null
    var lottieProgress: Float? = null

    if (lottieAnimation) {
        val preLoaderLottieComposition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.pulse2)
        )
        val preLoaderProgress by animateLottieCompositionAsState(
            preLoaderLottieComposition,
            iterations = LottieConstants.IterateForever,
            isPlaying = true
        )
        lottieComposition = preLoaderLottieComposition
        lottieProgress = preLoaderProgress
    }

    TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
            text?.let {
                Text(
                    text = it,
                    modifier = modifier
                        .fillMaxWidth()
                        .offset(x = (-13).dp)
                        .padding(horizontal = 16.dp),
                    textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.displaySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }, colors = TopAppBarDefaults.topAppBarColors(
            containerColor = backgroundToolbar,
            titleContentColor = textColor
        ),
        actions = {

            onRightIconSecondClicked?.let { profileAction ->

                IconButton(onClick = profileAction, modifier = Modifier.size(50.dp)) {
                    rightIconSecondImageVector?.let {
                        lottieComposition?.let {
                            LottieAnimation(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RectangleShape)
                                    .background(color = Color.Unspecified),
                                composition = it,
                                progress = lottieProgress ?: 0f,
                                contentScale = ContentScale.Crop
                            )
                        }
                        Icon(
                            modifier = Modifier.alpha(if (lottieAnimation) 1f else 1f),
                            imageVector = it,
                            contentDescription = "close",
                            tint = tintRightIconSecond
                        )

                    }

                }
            }
            onRightIconClicked?.let { rightAction ->
                IconButton(onClick = rightAction) {
                    Icon(
                        imageVector = rightImageVector,
                        contentDescription = "close",
                        tint = tintImageRight
                    )
                }
            }

        },
        navigationIcon = {
            onLeftIconClicked?.let { actionLeft ->
                IconButton(onClick = { actionLeft() }) {
                    Icon(
                        imageVector = leftImageVector,
                        contentDescription = "back",
                        tint = tintImageLeft
                    )
                }
            }
        }
    )
}

@Preview(showBackground = true, showSystemUi = false)
@Composable
private fun BasicHeaderPreview() {
    ReportsGoTheme {
        Header(text = "Toolbar")
    }
}

@Preview(showBackground = true, showSystemUi = false)
@Composable
private fun RightActionHeaderPreview() {
    ReportsGoTheme {
        Header(text = "Toolbar", onRightIconClicked = {})
    }
}

@Preview(showBackground = true, showSystemUi = false)
@Composable
private fun LeftActionHeaderPreview() {
    ReportsGoTheme {
        Header(text = "showLeftActionHeader", onLeftIconClicked = {})
    }
}

@Preview(showBackground = false, showSystemUi = false)
@Composable
private fun BothActionHeaderPreview() {
    ReportsGoTheme {
        Header(
            text = "Toolbar",
            onLeftIconClicked = {},
            onRightIconClicked = {},
            lottieAnimation = true,
            rightIconSecondImageVector = Icons.Filled.ArrowBackIosNew,
            onRightIconSecondClicked = {},
            rightImageVector = Icons.Filled.ArrowBackIosNew,
            tintRightIconSecond = Color.Red,
            tintImageRight = Color.Green
        )
    }
}