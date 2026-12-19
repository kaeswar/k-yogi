package com.kyogi

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

abstract class JsonListStore<T>(private val file: File) {

    private val mutable by lazy { MutableStateFlow(read()) }
    val items: StateFlow<List<T>> get() = mutable

    protected abstract fun toJson(item: T): JSONObject
    protected abstract fun fromJson(json: JSONObject): T

    @Synchronized
    protected fun write(list: List<T>) {
        file.writeText(JSONArray(list.map(::toJson)).toString())
        mutable.value = list
    }

    private fun read(): List<T> {
        if (!file.exists()) return emptyList()
        val array = JSONArray(file.readText())
        return (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
    }
}
