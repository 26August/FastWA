package com.fastwa.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    companion object {
        private const val STORAGE_KEY = "fastwa_history_v1"
        private const val PREFS_NAME = "fastwa_prefs"
        private const val MAX_HISTORY = 5
        private const val AD_URL = "https://uplcm.com/4/12606332"
        private const val PKG_WA = "com.whatsapp"
        private const val PKG_WAB = "com.whatsapp.w4b"

        private val KNOWN_CODES = arrayOf(
            "673", "855", "856", "670", "852", "886", "880", "966", "971", "974", "965",
            "62", "60", "65", "66", "63", "84", "95", "81", "82", "86", "91", "92", "90",
            "20", "61", "64", "44", "49", "31", "33", "39", "34", "55", "7", "1"
        )
    }

    private lateinit var countryCodeSelect: Spinner
    private lateinit var manualCodeInput: EditText
    private lateinit var phoneInput: EditText
    private lateinit var clearPhoneBtn: ImageButton
    private lateinit var pasteBtn: Button
    private lateinit var cleanNotice: TextView
    private lateinit var messageInput: EditText
    private lateinit var clearMsgBtn: Button
    private lateinit var targetWA: Button
    private lateinit var targetWAB: Button
    private lateinit var targetHint: TextView
    private lateinit var startChatBtn: Button
    private lateinit var copyLinkBtn: ImageButton
    private lateinit var adCard: LinearLayout
    private lateinit var historySection: LinearLayout
    private lateinit var historyList: LinearLayout
    private lateinit var clearHistoryBtn: Button

    private val countryCodes = arrayOf(
        "62", "60", "65", "673", "66", "63", "84", "855", "856", "95", "670",
        "81", "82", "86", "852", "886", "91", "92", "880", "966", "971", "974",
        "965", "90", "20", "61", "64", "44", "49", "31", "33", "39", "34", "7", "1", "55"
    )

    private val countryLabels = arrayOf(
        "ID +62", "MY +60", "SG +65", "BN +673", "TH +66", "PH +63", "VN +84",
        "KH +855", "LA +856", "MM +95", "TL +670", "JP +81", "KR +82", "CN +86",
        "HK +852", "TW +886", "IN +91", "PK +92", "BD +880", "SA +966", "AE +971",
        "QA +974", "KW +965", "TR +90", "EG +20", "AU +61", "NZ +64", "GB +44",
        "DE +49", "NL +31", "FR +33", "IT +39", "ES +34", "RU +7", "US +1", "BR +55"
    )

    private var selectedTarget = "wa"

    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private val interFont by lazy { resources.getFont(R.font.inter) }

    private data class Normalized(val digits: String, val detectedCode: String?, val hadFormatting: Boolean)
    private data class HistoryItem(
        val countryCode: String,
        val number: String,
        val fullPhone: String,
        val previewMsg: String,
        val timestamp: Long
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        bindViews()
        setupCountrySpinner()
        setupListeners()
        updateTargetUi()
        renderHistory()
    }

    private fun bindViews() {
        countryCodeSelect = findViewById(R.id.countryCodeSelect)
        manualCodeInput = findViewById(R.id.manualCodeInput)
        phoneInput = findViewById(R.id.phoneInput)
        clearPhoneBtn = findViewById(R.id.clearPhoneBtn)
        pasteBtn = findViewById(R.id.pasteBtn)
        cleanNotice = findViewById(R.id.cleanNotice)
        messageInput = findViewById(R.id.messageInput)
        clearMsgBtn = findViewById(R.id.clearMsgBtn)
        targetWA = findViewById(R.id.targetWA)
        targetWAB = findViewById(R.id.targetWAB)
        targetHint = findViewById(R.id.targetHint)
        startChatBtn = findViewById(R.id.startChatBtn)
        copyLinkBtn = findViewById(R.id.copyLinkBtn)
        adCard = findViewById(R.id.adCard)
        historySection = findViewById(R.id.historySection)
        historyList = findViewById(R.id.historyList)
        clearHistoryBtn = findViewById(R.id.clearHistoryBtn)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showToast(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    // ---------- Country code ----------

    private fun setupCountrySpinner() {
        val labels = countryLabels + "Manual"
        val adapter = ArrayAdapter(this, R.layout.item_spinner_selected, labels)
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        countryCodeSelect.adapter = adapter
        countryCodeSelect.setSelection(0)
        countryCodeSelect.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == countryCodes.size) {
                    manualCodeInput.visibility = View.VISIBLE
                } else {
                    manualCodeInput.visibility = View.GONE
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun getActiveCountryCode(): String {
        val pos = countryCodeSelect.selectedItemPosition
        if (pos == countryCodes.size) {
            val manual = manualCodeInput.text.toString().filter { it in '0'..'9' }
            return manual.ifEmpty { "62" }
        }
        return countryCodes.getOrElse(pos) { "62" }
    }

    private fun selectCountryCode(code: String) {
        val idx = countryCodes.indexOf(code)
        if (idx >= 0) {
            countryCodeSelect.setSelection(idx)
            manualCodeInput.visibility = View.GONE
        } else {
            countryCodeSelect.setSelection(countryCodes.size)
            manualCodeInput.visibility = View.VISIBLE
            manualCodeInput.setText(code.take(4))
        }
    }

    // ---------- Phone normalization ----------

    private fun normalizePhoneNumber(rawInput: String?): Normalized {
        val raw = (rawInput ?: "").trim()
        var hadFormatting = raw.any { it !in '0'..'9' }
        var digits = raw.filter { it in '0'..'9' }
        var detectedCode: String? = null

        if (raw.startsWith("+")) {
            for (code in KNOWN_CODES) {
                if (digits.startsWith(code)) {
                    detectedCode = code
                    digits = digits.substring(code.length)
                    break
                }
            }
        } else if (digits.startsWith("62") && digits.length >= 10) {
            detectedCode = "62"
            digits = digits.substring(2)
            hadFormatting = true
        } else if (digits.startsWith("0")) {
            digits = digits.trimStart('0')
            hadFormatting = true
        }

        return Normalized(digits, detectedCode, hadFormatting)
    }

    private fun applyNormalized(res: Normalized) {
        res.detectedCode?.let { selectCountryCode(it) }
        phoneInput.setText(res.digits)
        phoneInput.setSelection(phoneInput.text.length)
        clearPhoneBtn.visibility = if (res.digits.isEmpty()) View.GONE else View.VISIBLE
        cleanNotice.visibility =
            if (res.hadFormatting && res.digits.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun applyTemplate(text: String) {
        messageInput.setText(text)
        messageInput.setSelection(messageInput.text.length)
        clearMsgBtn.visibility = View.VISIBLE
        messageInput.requestFocus()
    }

    // ---------- URL + opening ----------

    private fun buildWhatsAppUrl(fullPhone: String, message: String): String {
        val encoded = Uri.encode(message.trim())
        return if (selectedTarget == "wab") {
            "https://api.whatsapp.com/send?phone=$fullPhone" +
                if (encoded.isNotEmpty()) "&text=$encoded" else ""
        } else {
            "https://wa.me/$fullPhone" +
                if (encoded.isNotEmpty()) "?text=$encoded" else ""
        }
    }

    private fun openWhatsApp(url: String): Boolean {
        val pkg = if (selectedTarget == "wab") PKG_WAB else PKG_WA
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { setPackage(pkg) }
        return try {
            startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            val appName = if (selectedTarget == "wab") "WA Business" else "WhatsApp"
            showToast("$appName is not installed")
            false
        }
    }

    // ---------- Local history ----------

    private fun loadHistory(): MutableList<HistoryItem> {
        val list = mutableListOf<HistoryItem>()
        val raw = prefs.getString(STORAGE_KEY, null) ?: return list
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val countryCode = obj.optString("countryCode")
                val number = obj.optString("number")
                val fullPhone = obj.optString("fullPhone")
                if (countryCode.isEmpty() || number.isEmpty() || fullPhone.isEmpty()) continue
                list.add(
                    HistoryItem(
                        countryCode = countryCode,
                        number = number,
                        fullPhone = fullPhone,
                        previewMsg = obj.optString("previewMsg"),
                        timestamp = obj.optLong("timestamp")
                    )
                )
            }
        } catch (_: Exception) {
            // Corrupted prefs: fall back to empty history.
        }
        return list
    }

    private fun saveToHistory(countryCode: String, number: String, message: String) {
        val fullPhone = countryCode + number
        val history = loadHistory().filter { it.fullPhone != fullPhone }.toMutableList()
        history.add(
            0,
            HistoryItem(
                countryCode = countryCode,
                number = number,
                fullPhone = fullPhone,
                previewMsg = message.trim().take(36),
                timestamp = System.currentTimeMillis()
            )
        )

        val arr = JSONArray()
        history.take(MAX_HISTORY).forEach { item ->
            arr.put(JSONObject().apply {
                put("countryCode", item.countryCode)
                put("number", item.number)
                put("fullPhone", item.fullPhone)
                put("previewMsg", item.previewMsg)
                put("timestamp", item.timestamp)
            })
        }
        prefs.edit().putString(STORAGE_KEY, arr.toString()).apply()
        renderHistory()
    }

    private fun renderHistory() {
        historyList.removeAllViews()
        val history = loadHistory()
        if (history.isEmpty()) {
            historySection.visibility = View.GONE
            return
        }
        historySection.visibility = View.VISIBLE

        history.forEachIndexed { index, item ->
            if (index > 0) {
                historyList.addView(View(this).apply {
                    setBackgroundColor(getColor(R.color.hairline))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                })
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }

            val displayPhone = "+${item.countryCode} ${item.number}"
            val subText = item.previewMsg.ifEmpty { "Direct chat" }

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val phoneView = TextView(this).apply {
                text = displayPhone
                textSize = 12f
                setTextColor(getColor(R.color.text_zinc_200))
                setTypeface(interFont, Typeface.BOLD)
                fontFeatureSettings = "tnum"
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }

            val subView = TextView(this).apply {
                text = subText
                textSize = 11f
                setTextColor(getColor(R.color.text_dim))
                typeface = interFont
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }

            textCol.addView(phoneView)
            textCol.addView(subView)

            val openBtn = TextView(this).apply {
                text = "Open"
                textSize = 11f
                setTextColor(getColor(R.color.text_secondary))
                typeface = interFont
                background = getDrawable(R.drawable.bg_chip)
                setPadding(dp(10), dp(5), dp(10), dp(5))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(8) }
            }
            openBtn.setOnClickListener {
                val url = buildWhatsAppUrl(item.fullPhone, messageInput.text.toString())
                if (openWhatsApp(url)) showToast("Opening $displayPhone")
            }

            row.addView(textCol)
            row.addView(openBtn)
            historyList.addView(row)
        }
    }

    // ---------- Listeners ----------

    private fun setupListeners() {
        phoneInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                clearPhoneBtn.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
                cleanNotice.visibility = View.GONE
            }
        })

        clearPhoneBtn.setOnClickListener {
            phoneInput.setText("")
            clearPhoneBtn.visibility = View.GONE
            cleanNotice.visibility = View.GONE
            phoneInput.requestFocus()
        }

        pasteBtn.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = clipboard.primaryClip
            val text = if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).coerceToText(this)?.toString()
            } else {
                null
            }

            if (text.isNullOrBlank()) {
                showToast("Clipboard is empty")
                return@setOnClickListener
            }

            val res = normalizePhoneNumber(text)
            if (res.digits.isEmpty()) {
                showToast("No phone number found in clipboard")
                return@setOnClickListener
            }

            applyNormalized(res)
            showToast("Number pasted & formatted")
        }

        messageInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                clearMsgBtn.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
        })

        clearMsgBtn.setOnClickListener {
            messageInput.setText("")
            clearMsgBtn.visibility = View.GONE
            messageInput.requestFocus()
        }

        findViewById<Button>(R.id.templateAsk).setOnClickListener {
            applyTemplate(getString(R.string.tpl_ask))
        }
        findViewById<Button>(R.id.templateAvailable).setOnClickListener {
            applyTemplate(getString(R.string.tpl_available))
        }
        findViewById<Button>(R.id.templateDelivery).setOnClickListener {
            applyTemplate(getString(R.string.tpl_delivery))
        }

        targetWA.setOnClickListener {
            selectedTarget = "wa"
            updateTargetUi()
        }
        targetWAB.setOnClickListener {
            selectedTarget = "wab"
            updateTargetUi()
        }

        adCard.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AD_URL)))
            } catch (e: ActivityNotFoundException) {
                showToast("No browser available")
            }
        }

        startChatBtn.setOnClickListener {
            val rawPhone = phoneInput.text.toString()
            val res = normalizePhoneNumber(rawPhone)
            if (res.digits.length < 6) {
                showToast("Enter a valid phone number")
                phoneInput.requestFocus()
                return@setOnClickListener
            }

            applyNormalized(res)
            val countryCode = getActiveCountryCode()
            val fullPhone = countryCode + res.digits
            val message = messageInput.text.toString()
            val url = buildWhatsAppUrl(fullPhone, message)

            saveToHistory(countryCode, res.digits, message)
            if (openWhatsApp(url)) showToast("Opening WhatsApp...")
        }

        copyLinkBtn.setOnClickListener {
            val res = normalizePhoneNumber(phoneInput.text.toString())
            if (res.digits.length < 6) {
                showToast("Enter a number first to copy link")
                phoneInput.requestFocus()
                return@setOnClickListener
            }

            val fullPhone = getActiveCountryCode() + res.digits
            val url = buildWhatsAppUrl(fullPhone, messageInput.text.toString())
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("WhatsApp link", url))
            showToast("WhatsApp link copied")
        }

        clearHistoryBtn.setOnClickListener {
            prefs.edit().remove(STORAGE_KEY).apply()
            renderHistory()
            showToast("History cleared")
        }

        phoneInput.setOnEditorActionListener { _, actionId, event ->
            val isEnter = actionId == EditorInfo.IME_ACTION_GO ||
                actionId == EditorInfo.IME_ACTION_DONE ||
                actionId == EditorInfo.IME_ACTION_SEND ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isEnter) {
                startChatBtn.performClick()
                true
            } else {
                false
            }
        }
    }

    private fun updateTargetUi() {
        val isWa = selectedTarget == "wa"
        targetWA.setBackgroundResource(if (isWa) R.drawable.bg_seg_active else R.drawable.bg_seg_inactive)
        targetWAB.setBackgroundResource(if (isWa) R.drawable.bg_seg_inactive else R.drawable.bg_seg_active)
        targetWA.setTextColor(getColor(if (isWa) R.color.seg_active_text else R.color.text_muted))
        targetWAB.setTextColor(getColor(if (isWa) R.color.text_muted else R.color.seg_active_text))
        targetHint.setText(if (isWa) R.string.hint_wa else R.string.hint_wab)
    }
}
