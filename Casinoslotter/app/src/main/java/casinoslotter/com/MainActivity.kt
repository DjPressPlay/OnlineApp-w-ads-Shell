package casinoslotter.com

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.http.SslError
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.MutableLiveData
import casinoslotter.com.databinding.ActivityMainBinding
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.android.synthetic.main.layout_native_exitdialogue.view.*
import kotlin.system.exitProcess


class MainActivity : AppCompatActivity() {
    private var myUrl = "https://casinoslotter.com/"
    private var binding: ActivityMainBinding? = null
    private var adLoader: AdLoader? = null
    private var exitDialog: AlertDialog? = null
    lateinit var adRequest: AdRequest
    var isInternetAvailable: MutableLiveData<Boolean> = MutableLiveData(false)
    private val TAG = "MainActivity"
    var mInterstitialAd: InterstitialAd? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding?.root)
        MobileAds.initialize(this)
        adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            this,
            R.string.interstitial_ad_unit.toString(),
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {

                    mInterstitialAd = null
                }

                override fun onAdLoaded(interstitialAd: InterstitialAd) {
                    mInterstitialAd = interstitialAd
                    mInterstitialAd?.show(this@MainActivity)
                }
            })

        loadWebsite()
        /*val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        connectivityManager.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                it.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        //take action when network connection is gained

                        binding?.webView?.visibility = View.VISIBLE
                        binding?.errorLo?.visibility = View.INVISIBLE
                    }

                    override fun onLost(network: Network) {
                        //take action when network connection is lost
                        binding?.webView?.visibility = View.INVISIBLE
                        binding?.errorLo?.visibility = View.VISIBLE
                    }
                })
            }
        }*/

        val connectivityManager = this.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkRequest = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        connectivityManager.registerNetworkCallback(networkRequest, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isInternetAvailable.postValue(true)
            }

            override fun onLost(network: Network) {
                isInternetAvailable.postValue(false)
            }

            override fun onUnavailable() {
                isInternetAvailable.postValue(false)
            }
        })

        isInternetAvailable.observe(this){isConnected ->
            if (isConnected){
                loadWebsite()
                binding?.webView?.visibility = View.VISIBLE
                binding?.errorLo?.visibility = View.INVISIBLE
            }else{
                binding?.webView?.visibility = View.INVISIBLE
                binding?.errorLo?.visibility = View.VISIBLE
            }
        }


        loadExitDialog()
        binding?.tryAgain?.setOnClickListener {
            loadWebsite()
        }


    }

    private fun loadWebsite() {
        binding?.webView?.webViewClient = CustomWebViewClient()
        binding?.webView?.settings?.javaScriptEnabled = true
        binding?.webView?.settings?.domStorageEnabled = true
        binding?.webView?.overScrollMode = WebView.OVER_SCROLL_NEVER
        binding?.webView?.loadUrl(myUrl)
    }

    inner class CustomWebViewClient : WebViewClient() {

        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?
        ) {
            val alertDialog =
                AlertDialog.Builder(this@MainActivity, R.style.CustomAlertDialog)
            val view = LayoutInflater.from(this@MainActivity)
                .inflate(R.layout.custom_popup_view, null, false)
            view.findViewById<TextView>(R.id.Exist).text = "SslError"
            view.findViewById<TextView>(R.id.Description).text =
                R.string.notification_error_ssl_cert_invalid.toString()
            val contBtn: TextView = view.findViewById(R.id.ExistBtn)
            val cancelBtn: TextView = view.findViewById(R.id.NotNow)
            alertDialog.setView(view)
            val dialog = alertDialog.create()
            contBtn.text = "Continue"
            cancelBtn.text = "Cancel"
            contBtn.setOnClickListener {
                handler?.proceed()
                dialog.dismiss()
            }
            cancelBtn.setOnClickListener {
                handler?.cancel()
                dialog.dismiss()
            }
            dialog.show()

        }

        override fun onPageFinished(view: WebView?, url: String?) {
            binding?.progressLo?.visibility = View.GONE
            binding?.errorLo?.visibility = View.GONE
            binding?.webView?.visibility = View.VISIBLE

        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            binding?.progressLo?.visibility = View.VISIBLE
        }

        override fun onReceivedError(
            view: WebView?, request: WebResourceRequest?, error: WebResourceError?
        ) {
            binding?.errorLo?.visibility = View.VISIBLE
            binding?.webView?.visibility = View.GONE
        }

        override fun onLoadResource(view: WebView?, url: String?) {
            Log.e("onLoad", "onLoadResource: ")
        }

    }

    override fun onBackPressed() {
        if (binding?.webView?.canGoBack() == true) {
            binding?.webView?.goBack()
        } else {
            exitDialog?.show()
        }
    }

    private fun loadExitDialog() {
        val builder = AlertDialog.Builder(this, R.style.CustomAlertDialog)
        val view =
            LayoutInflater.from(this).inflate(R.layout.custom_popup_view, null)
        val title: TextView = view.findViewById(R.id.Exist)
        val description: TextView = view.findViewById(R.id.Description)
        val existBtn: TextView = view.findViewById(R.id.ExistBtn)
        val notNow: TextView = view.findViewById(R.id.NotNow)
        val frameLayout: FrameLayout = view.findViewById(R.id.adLayoutInExit)
        val sharedPreferences: SharedPreferences =
            this.getSharedPreferences("isRated", Context.MODE_PRIVATE)
        val editor: SharedPreferences.Editor = sharedPreferences.edit()
        editor.putBoolean("isRated", false)
        editor.apply()
        loadNativeAd(frameLayout, R.layout.layout_native_exitdialogue)

        title.text = "EXIT!"
        description.text = "Are you sure you want to exit?"
        existBtn.text = "Exit"
        notNow.text = "Not Now"

        existBtn.setOnClickListener {
            exitProcess(0)
        }
        notNow.setOnClickListener {
            exitDialog?.dismiss()
        }
        builder.setView(view)
        exitDialog = builder.create()
    }

    private fun loadNativeAd(frameLayout: FrameLayout, @LayoutRes adLayout: Int) {

        adLoader = AdLoader.Builder(this, R.string.native_ad_unit.toString())
            .forNativeAd { ad: NativeAd ->
                // Show the ad.
                val adView = layoutInflater.inflate(adLayout, null) as NativeAdView
                val adHeadline = adView.findViewById<TextView>(R.id.ad_headline)
                val adIV = adView.findViewById<MediaView>(R.id.ad_icon)
                adView.findViewById<TextView>(R.id.ad_body).text = ad.body
                ad.mediaContent?.let { adIV.mediaContent = it }
                adIV.setImageScaleType(ImageView.ScaleType.CENTER_CROP)
                adView.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
                    override fun onChildViewRemoved(p0: View?, p1: View?) = Unit

                    override fun onChildViewAdded(parent: View?, child: View?) {
                        if (child is ImageView) {
                            child.adjustViewBounds = true
                            child.scaleType = ImageView.ScaleType.CENTER_CROP
                        }

                    }
                })
                adView.mediaView = adView.ad_icon
                adHeadline.text = ad.headline
                val adsButton =
                    adView.findViewById<TextView>(R.id.ad_call_to_action)
                adsButton.text = ad.callToAction
                val nativeAdView =
                    adView.findViewById<NativeAdView>(R.id.nativeAdsview)
                nativeAdView.callToActionView = adView.ad_call_to_action
                nativeAdView.callToActionView = adView.ad_headline
                nativeAdView.callToActionView = adIV
                nativeAdView.setNativeAd(ad)
                frameLayout.removeAllViews()
                frameLayout.addView(adView)
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    // Handle the failure by logging, altering the UI, and so on.
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    Log.e("MainActivity", "onAdImpression: ")
                }

                override fun onAdOpened() {
                    super.onAdOpened()
                    adLoader?.loadAd(adRequest)
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    // Methods in the NativeAdOptions.Builder class can be
                    // used here to specify individual options settings.
                    .build()
            )
            .build()
        adLoader?.loadAd(AdRequest.Builder().build())
    }
}