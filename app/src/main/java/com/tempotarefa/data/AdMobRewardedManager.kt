package com.tempotarefa.data

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.tempotarefa.BuildConfig

class AdMobRewardedManager(private val appContext: Context) {
    private var rewardedAd: RewardedAd? = null
    private var carregando = false

    fun inicializar() {
        runCatching {
            MobileAds.initialize(appContext) {
                carregarAnuncio()
            }
        }
    }

    fun carregarAnuncio(onResultado: ((Boolean) -> Unit)? = null) {
        if (rewardedAd != null) {
            onResultado?.invoke(true)
            return
        }
        if (carregando) return
        carregando = true

        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            BuildConfig.ADMOB_REWARDED_AD_UNIT_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    carregando = false
                    rewardedAd = ad
                    onResultado?.invoke(true)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    carregando = false
                    rewardedAd = null
                    onResultado?.invoke(false)
                }
            }
        )
    }

    fun exibirAnuncio(
        activity: Activity,
        onRecompensa: () -> Unit,
        onMensagem: (String) -> Unit
    ) {
        val adAtual = rewardedAd
        if (adAtual == null) {
            onMensagem("Carregando anúncio... tente novamente em alguns segundos.")
            carregarAnuncio { carregou ->
                if (carregou) {
                    onMensagem("Anúncio pronto! Toque novamente para assistir e apoiar.")
                } else {
                    onMensagem("Nenhum anúncio disponível no momento. Verifique sua conexão.")
                }
            }
            return
        }

        var recebeuRecompensa = false
        adAtual.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                carregarAnuncio()
                if (!recebeuRecompensa) {
                    onMensagem("Anúncio fechado antes do fim. Obrigado por considerar apoiar!")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                carregarAnuncio()
                onMensagem("Não foi possível exibir o anúncio agora. Tente novamente.")
            }
        }

        adAtual.show(activity) {
            recebeuRecompensa = true
            onRecompensa()
            onMensagem("Muito obrigado pelo apoio! Seu incentivo ajuda a manter o TempoTarefa gratuito.")
        }
    }
}
