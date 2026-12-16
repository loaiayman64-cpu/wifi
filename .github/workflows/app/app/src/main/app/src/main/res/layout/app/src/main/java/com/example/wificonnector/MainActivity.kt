package com.example.wificonnector

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private lateinit var wifiManager: WifiManager
    private lateinit var connectivityManager: ConnectivityManager
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private lateinit var listWifi: ListView
    private lateinit var etSsid: EditText
    private lateinit var etPassword: EditText
    private val wifiList = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>

    private val wifiScanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val results = wifiManager.scanResults
                wifiList.clear()
                for (result in results) {
                    if (result.SSID.isNotEmpty() && !wifiList.contains(result.SSID)) {
                        wifiList.add(result.SSID)
                    }
                }
                adapter.notifyDataSetChanged()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        listWifi = findViewById(R.id.listWifi)
        etSsid = findViewById(R.id.etSsid)
        etPassword = findViewById(R.id.etPassword)
        val btnScan = findViewById<Button>(R.id.btnScan)
        val btnConnect = findViewById<Button>(R.id.btnConnect)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, wifiList)
        listWifi.adapter = adapter

        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101)

        listWifi.setOnItemClickListener { _, _, position, _ ->
            etSsid.setText(wifiList[position])
        }

        btnScan.setOnClickListener {
            registerReceiver(wifiScanReceiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
            val started = wifiManager.startScan()
            if (!started) {
                Toast.makeText(this, "تأكد من تفعيل الواي فاي والموقع (GPS)", Toast.LENGTH_SHORT).show()
            }
        }

        btnConnect.setOnClickListener {
            val ssid = etSsid.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (ssid.isEmpty() || password.length < 8) {
                Toast.makeText(this, "أدخل اسم الشبكة وكلمة سر لا تقل عن 8 خانات", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                connectToWifi(ssid, password)
            } else {
                Toast.makeText(this, "يتطلب أندرويد 10 أو أحدث", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun connectToWifi(ssid: String, password: String) {
        networkCallback?.let { connectivityManager.unregisterNetworkCallback(it) }

        val specifier = WifiNetworkSpecifier.Builder()
            .setSsid(ssid)
            .setWpa2Passphrase(password)
            .build()

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .setNetworkSpecifier(specifier)
            .build()

        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                connectivityManager.bindProcessToNetwork(network)
                runOnUiThread {
                    Toast.makeText(applicationContext, "تم الاتصال بـ $ssid", Toast.LENGTH_LONG).show()
                }
            }

            override fun onUnavailable() {
                runOnUiThread {
                    Toast.makeText(applicationContext, "تعذر الاتصال بالشبكة", Toast.LENGTH_LONG).show()
                }
            }
        }

        connectivityManager.requestNetwork(request, networkCallback!!)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(wifiScanReceiver) } catch (_: Exception) {}
    }
}
