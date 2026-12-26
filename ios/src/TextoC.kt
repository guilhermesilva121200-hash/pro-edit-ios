package android.text.format
object DateUtils { fun getRelativeTimeSpanString(t: Long): CharSequence { val s = (java.lang.System.currentTimeMillis() - t) / 1000; fun n(q: Long, um: String, m: String) = "há $q " + if (q == 1L) um else m
            return when { s < 60 -> "há 0 minutos"; s < 3600 -> n(s / 60, "minuto", "minutos"); s < 86400 -> n(s / 3600, "hora", "horas"); s < 2 * 86400 -> "ontem"; s < 7 * 86400 -> n(s / 86400, "dia", "dias"); else -> java.text.SimpleDateFormat("d 'de' MMM 'de' yyyy", java.util.Locale("pt", "BR")).format(java.util.Date(t)) } } }
