package de.stefanmedack.ccctv.ui.main.home

import de.stefanmedack.ccctv.model.UpdateState
import de.stefanmedack.ccctv.ui.main.home.uiModel.HomeUiModel
import io.reactivex.Flowable

internal interface Inputs {
    fun startUpdate()
}

internal interface Outputs {
    val data: Flowable<HomeUiModel>
    val updateState: Flowable<UpdateState>
}