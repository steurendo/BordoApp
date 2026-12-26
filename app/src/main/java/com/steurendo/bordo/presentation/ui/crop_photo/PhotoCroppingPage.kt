package com.steurendo.bordo.presentation.ui.crop_photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.steurendo.bordo.domain.cropping.CropCorner
import com.steurendo.bordo.domain.cropping.CropSide
import com.steurendo.bordo.presentation.common.shared_models.getPhoto
import com.steurendo.bordo.presentation.common.shared_modules.PinchCornersReactor

@Composable
fun PhotoCroppingPage(
    onClickBack: () -> Unit,
    onClickSave: () -> Unit,
    vm: PhotoCroppingViewModel
) {
    val uiState by vm.uiState.collectAsState()

    PhotoCroppingTemplate(
        onClickBack = onClickBack,
        onClickRestore = { vm.restoreCropMask() },
        onClickSave = {
            vm.saveCropping()
            onClickSave()
        },
        onChangeCroppingMode = { vm.setCroppingMode(it) },
        pinchCornersReactor = PinchCornersReactor(
            onPinchLeftTop = { x, y -> vm.pinchCorner(CropCorner.LeftTop, offsetX = x, offsetY = y) },
            onPinchRightTop = { x, y -> vm.pinchCorner(CropCorner.RightTop, offsetX = x, offsetY = y) },
            onPinchBottomRight = { x, y -> vm.pinchCorner(CropCorner.BottomRight, offsetX = x, offsetY = y) },
            onPinchBottomLeft = { x, y -> vm.pinchCorner(CropCorner.BottomLeft, offsetX = x, offsetY = y) },
            onPinchLeft = { x, _ -> vm.pinchSide(CropSide.Left, offset = x) },
            onPinchTop = { _, y -> vm.pinchSide(CropSide.Top, offset = y) },
            onPinchRight = { x, _ -> vm.pinchSide(CropSide.Right, offset = x) },
            onPinchBottom = { _, y -> vm.pinchSide(CropSide.Bottom, offset = y) },
        ),
        moveCropMask = { x, y -> vm.moveCropMask(offsetX = x, offsetY = y) },
        photo = uiState.album.getPhoto(uiState.photoIndex),
        croppingMode = uiState.croppingMode,
        cropMask = uiState.newCropMask
    )
}