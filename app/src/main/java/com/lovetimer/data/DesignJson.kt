package com.lovetimer.data

import com.lovetimer.design.DesignSpec
import org.json.JSONObject

/** DesignSpec ↔ JSON 문자열 (Android 내장 org.json 사용) */
object DesignJson {
    fun encode(spec: DesignSpec): String {
        val o = JSONObject()
        spec.toMap().forEach { (k, v) -> o.put(k, v ?: JSONObject.NULL) }
        return o.toString()
    }

    fun decode(json: String): DesignSpec = runCatching {
        val o = JSONObject(json)
        val map = HashMap<String, Any?>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = if (o.isNull(k)) null else o.get(k)
        }
        DesignSpec.fromMap(map)
    }.getOrDefault(DesignSpec())
}
