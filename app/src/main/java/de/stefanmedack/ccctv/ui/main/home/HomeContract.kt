package de.stefanmedack.ccctv.ui.main.home

import de.stefanmedack.ccctv.model.Resource
import de.stefanmedack.ccctv.ui.main.home.uiModel.HomeUiModel
import io.reactivex.Flowable

internal interface Inputs {
    fun retryUpdate()
}

internal interface Outputs {
    val data: Flowable<HomeUiModel>
    val updateState: Flowable<Resource<Unit>>
}