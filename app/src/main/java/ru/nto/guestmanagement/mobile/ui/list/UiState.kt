package ru.nto.guestmanagement.mobile.ui.list


data class ListUiState(
    val filter: Filter,
    val list: List<Card>? = null,
    val isLoading: Boolean,
    val error: String,
    val secondError: String
)
