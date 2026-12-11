package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.orders.new_order

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.ClientItem
import com.epacheco.reports.compose_reformat.general_components.Header
import com.epacheco.reports.compose_reformat.general_components.InputTextField
import com.epacheco.reports.compose_reformat.general_components.ButtonItem
import com.epacheco.reports.compose_reformat.general_components.TextButtonItem
import com.epacheco.reports.compose_reformat.general_components.SecondaryItem
import com.epacheco.reports.compose_reformat.general_components.TextDivider
import com.epacheco.reports.compose_reformat.general_components.dialogs.ReportsDialog
import com.epacheco.reports.compose_reformat.general_components.dialogs.picker_dialog.PickerDialog
import com.epacheco.reports.compose_reformat.model.clients.Client
import com.epacheco.reports.compose_reformat.ui.theme.GrayLight
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import com.epacheco.reports.compose_reformat.utils.extensions.toColor
import com.epacheco.reports.compose_reformat.utils.extensions.toHexString


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewOrderView(
    clientSelected: Client? = null,
    onInputStatus: Boolean = false,
    onInputStatusChanged: ((Boolean) -> Unit)? = null,
    onInputNameChanged: ((String) -> Unit)? = null,
    inputName: String? = null,
    onInputDescriptionChanged: ((String) -> Unit)? = null,
    inputDescription: String? = null,
    onInputSizeChanged: ((String) -> Unit)? = null,
    inputSize: String? = null,
    onInputIsNumericSize: Boolean = false,
    onInputIsNumericSizeChanged: ((Boolean) -> Unit)? = null,
    onInputColorChanged: ((String) -> Unit)? = null,
    inputColor: String? = null,
    inputColorCode: String? = null,
    onInputColorCodeChanged: ((String) -> Unit)? = null,
    onInputGenderChanged: ((String) -> Unit)? = null,
    inputGender: String? = null,
    orderToEdit: String? = null,
    orderNameToEdit: String? = null,
    onCreateOrder: (() -> Unit)? = null,
    onDeleteOrder: (() -> Unit?)? = null,
    onUpdateOrder: (() -> Unit?)? = null,
    onRemoveClient: (() -> Unit)? = null,
    onInputClientChanged: (() -> Unit)? = null,
    onBackPressed: (() -> Unit)? = null,
) {

    val listColorNames = stringArrayResource(R.array.colors_name_array)
    val listColorCode = stringArrayResource(R.array.colors_code_array)
    var genderPickerOpen by rememberSaveable { mutableStateOf(false) }
    var customColor by rememberSaveable { mutableStateOf("") }
    var showDialogConfirmDeleteOrder by remember { mutableStateOf(false) }

    var currentlySelected by rememberSaveable(saver = colourSaver()) {
        mutableStateOf(listColorCode[0].toColor())
    }

    Column {

        Header(
            text = stringResource(orderToEdit?.let { R.string.modify_order_title }
                ?: run { R.string.create_new_order_title }),
            backgroundToolbar = Color.Transparent,
            onRightIconClicked = {
                onBackPressed?.invoke()
            },
            textColor = MaterialTheme.colorScheme.primary,
            tintImageRight = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.padding(8.dp))
        clientSelected?.let { client ->
            ClientItem(
                modifier = Modifier.padding(horizontal = 16.dp),
                client = client,
                actionText = stringResource(
                    if (client.name.isEmpty()) R.string.search_client
                    else R.string.change_client
                ),
                iconAction = R.drawable.ic_error,
                onClickIcon = {
                    onRemoveClient?.invoke()
                },
                showFullName = true,
                onClick = {
                    onInputClientChanged?.invoke()
                },
            )
        } ?: run {
            SecondaryItem(
                modifier = Modifier.padding(horizontal = 16.dp),
                text = stringResource(R.string.search_client),
                icon = R.drawable.ic_vector_search_client,
                secondaryText = stringResource(R.string.client_not_selected),
                onClick = {
                    onInputClientChanged?.invoke()
                }
            )

        }

        Spacer(modifier = Modifier.padding(16.dp))
        TextDivider(
            text = stringResource(R.string.order_detail_title),
            modifier = Modifier
                .padding(bottom = 20.dp)
                .padding(horizontal = 12.dp),
            fontSize = 14.sp

        )

        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {

            orderToEdit?.let {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = onInputStatus,
                        onCheckedChange = { onInputStatusChanged?.invoke(!onInputStatus) }
                    )
                    Text(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clickable {
                                onInputStatusChanged?.invoke(!onInputStatus)
                            },
                        text = stringResource(R.string.new_order_status_title),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Light
                    )

                }
            }

            Spacer(modifier = Modifier.padding(8.dp))

            InputTextField(
                modifier = Modifier.padding(horizontal = 24.dp),
                textHint = stringResource(R.string.new_order_name_desc),
                textValue = inputName ?: "",
                onTextChange = { onInputNameChanged?.invoke(it) },
                capitalization = KeyboardCapitalization.Sentences,

                )
            Spacer(modifier = Modifier.padding(8.dp))

            InputTextField(
                modifier = Modifier.padding(horizontal = 24.dp),
                textHint = stringResource(R.string.new_order_description_desc),
                textValue = inputDescription ?: "",
                singleLine = false,
                onTextChange = { onInputDescriptionChanged?.invoke(it) },
                capitalization = KeyboardCapitalization.Sentences
            )
            Spacer(modifier = Modifier.padding(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))

                Text(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    text = stringResource(R.string.new_order_number_sizes),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.W400
                )

                Checkbox(
                    modifier = Modifier.padding(end = 8.dp),
                    checked = onInputIsNumericSize,
                    onCheckedChange = {
                        onInputSizeChanged?.invoke("")
                        onInputIsNumericSizeChanged?.invoke(!onInputIsNumericSize)
                    }
                )
            }


            // Pills multi-talla: tap agrega, tap en la agregada quita.
            // Se guarda separado por comas en order_size.
            val selectedSizes = parseCommaList(inputSize)
            val catalogSizes = stringArrayResource(
                if (onInputIsNumericSize) R.array.number_sizes_array
                else R.array.sizes_array
            ).toList()
            Text(
                modifier = Modifier.padding(horizontal = 24.dp),
                text = stringResource(R.string.new_order_size_desc),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.W400
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (catalogSizes + selectedSizes.filter { it !in catalogSizes })
                    .forEach { size ->
                        val isSelected = size in selectedSizes
                        SelectablePill(text = size, selected = isSelected) {
                            val updated = if (isSelected) {
                                selectedSizes - size
                            } else {
                                selectedSizes + size
                            }
                            onInputSizeChanged?.invoke(updated.joinToString(", "))
                        }
                    }
            }

            Spacer(modifier = Modifier.padding(8.dp))

            // Pills multi-color con punto de color; el personalizado
            // va sin código (gris en la tarjeta). Nombres y códigos se
            // guardan separados por comas, alineados por posición.
            val selectedColors = parseSelectedColors(inputColor, inputColorCode)
            val catalogColors = listColorNames.zip(listColorCode.toList())
            Text(
                modifier = Modifier.padding(horizontal = 24.dp),
                text = stringResource(R.string.new_order_color_desc),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.W400
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val catalogNames = catalogColors.map { it.first }
                val allColors = catalogColors +
                        selectedColors.filter { it.first !in catalogNames }
                allColors.forEach { (colorName, colorCode) ->
                    val isSelected = selectedColors.any { it.first == colorName }
                    SelectablePill(
                        text = colorName,
                        selected = isSelected,
                        dotColor = if (colorCode.isNotEmpty()) {
                            runCatching { colorCode.toColor() }
                                .getOrDefault(Color.Gray)
                        } else {
                            Color.Gray
                        }
                    ) {
                        val updated = if (isSelected) {
                            selectedColors.filter { it.first != colorName }
                        } else {
                            selectedColors + (colorName to colorCode)
                        }
                        onInputColorChanged?.invoke(
                            updated.joinToString(", ") { it.first }
                        )
                        onInputColorCodeChanged?.invoke(
                            updated.joinToString(", ") { it.second }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InputTextField(
                    modifier = Modifier.weight(1f),
                    textHint = "Otro color",
                    textValue = customColor,
                    onTextChange = { customColor = it },
                    capitalization = KeyboardCapitalization.Sentences,
                )
                TextButton(
                    enabled = customColor.isNotBlank() &&
                            selectedColors.none {
                                it.first.equals(customColor.trim(), ignoreCase = true)
                            },
                    onClick = {
                        val updated = selectedColors + (customColor.trim() to "")
                        onInputColorChanged?.invoke(
                            updated.joinToString(", ") { it.first }
                        )
                        onInputColorCodeChanged?.invoke(
                            updated.joinToString(", ") { it.second }
                        )
                        customColor = ""
                    }
                ) {
                    Text(text = "Agregar")
                }
            }

            Spacer(modifier = Modifier.padding(8.dp))

            InputTextField(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clickable {
                        genderPickerOpen = true
                    },
                textHint = stringResource(R.string.new_order_gender_desc),
                textValue = inputGender ?: "",
                enable = false
            )

            Spacer(modifier = Modifier.padding(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),

                verticalAlignment = Alignment.CenterVertically,
            ) {
                orderToEdit?.let {
                    TextButtonItem(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        textButton = stringResource(R.string.btn_delete),
                    ) {
                        showDialogConfirmDeleteOrder = true
                    }
                }

                ButtonItem(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    textButton = orderToEdit?.let {
                        stringResource(R.string.btn_update)

                    } ?: run { stringResource(R.string.btn_save) }) {

                    orderToEdit?.let {
                        onUpdateOrder?.invoke()
                    } ?: run {
                        onCreateOrder?.invoke()
                    }


                }
            }
            Spacer(modifier = Modifier.padding(24.dp))

        }
    }




    if (genderPickerOpen) {
        PickerDialog(
            items = stringArrayResource(R.array.gender_array),
            onDismiss = { genderPickerOpen = false },
            onValueSelected = {
                onInputGenderChanged?.invoke(it)
            }
        )
    }

    if (showDialogConfirmDeleteOrder) {
        ReportsDialog(
            imgDialog = R.drawable.ic_vector_remove,
            dialogTitle = stringResource(R.string.msg_delete_order_title),
            dialogSubTitle = stringResource(
                R.string.msg_delete_order_list_body,
                orderNameToEdit ?: ""
            ),
            confirmButtonText = stringResource(R.string.btn_ok),
            cancelButtonText = stringResource(R.string.btn_cancel),
            onDismissRequest = { showDialogConfirmDeleteOrder = false },
            onConfirmation = {
                showDialogConfirmDeleteOrder = false
                onDeleteOrder?.invoke()
            }
        )
    }
}

private fun parseCommaList(value: String?): List<String> =
    (value ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }

private fun parseSelectedColors(
    names: String?,
    codes: String?
): List<Pair<String, String>> {
    val colorNames = parseCommaList(names)
    // Sin filtrar vacíos: el código vacío es el color personalizado
    // y su posición debe seguir alineada con el nombre.
    val colorCodes = (codes ?: "").split(",").map { it.trim() }
    return colorNames.mapIndexed { index, name ->
        name to (colorCodes.getOrNull(index) ?: "")
    }
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    dotColor: Color? = null,
    onClick: () -> Unit
) {
    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = if (selected) "$text  ✕" else text,
            color = contentColor,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun GetBtnSelectColor(colorWrote: String) {
    val colorPosition = colorPosition(colorWrote)
    return if (colorPosition > -1) {
        Icon(
            painter = painterResource(R.drawable.ic_simple_dot),
            contentDescription = "close",
            tint = getTintColor(colorPosition)
        )
    } else {
        Image(
            modifier = Modifier.padding(6.dp),
            painter = painterResource(R.drawable.ic_select_color),
            contentDescription = "close"
        )
    }

}

fun colourSaver() = Saver<MutableState<Color>, String>(
    save = { state -> state.value.toHexString() },
    restore = { value -> mutableStateOf(value.toColor()) }
)

@Composable
fun colorPosition(currentColor: String): Int {
    return stringArrayResource(R.array.colors_name_array).indexOfLast { it == currentColor }
}

@Composable
fun getTintColor(position: Int): Color {
    return stringArrayResource(R.array.colors_code_array)[position].toColor()
}


@Preview(showSystemUi = false)
@Composable
fun NewOrderViewPreview() {
    ReportsGoTheme {
        NewOrderView(orderToEdit = "")
    }
}