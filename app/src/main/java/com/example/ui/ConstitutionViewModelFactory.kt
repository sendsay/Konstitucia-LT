package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.domain.repository.ConstitutionRepository
import com.example.ui.ConstitutionViewModelFactory
import com.example.ui.constitution.ConstitutionViewModel
import com.example.ui.exam.ExamViewModel
import com.example.ui.markers.MarkerDictionaryViewModel
import com.example.ui.mistakes.MistakesViewModel
import com.example.ui.settings.SettingsViewModel
import com.example.ui.stats.StatsViewModel
import com.example.ui.terms.TermsTrainerViewModel

class ConstitutionViewModelFactory(
    private val repository: ConstitutionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ConstitutionViewModel::class.java) ->
                ConstitutionViewModel(repository) as T
            modelClass.isAssignableFrom(MarkerDictionaryViewModel::class.java) ->
                MarkerDictionaryViewModel(repository) as T
            modelClass.isAssignableFrom(ExamViewModel::class.java) ->
                ExamViewModel(repository) as T
            modelClass.isAssignableFrom(TermsTrainerViewModel::class.java) ->
                TermsTrainerViewModel(repository) as T
            modelClass.isAssignableFrom(MistakesViewModel::class.java) ->
                MistakesViewModel(repository) as T
            modelClass.isAssignableFrom(StatsViewModel::class.java) ->
                StatsViewModel(repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
