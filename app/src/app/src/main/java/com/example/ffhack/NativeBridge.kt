package com.example.ffhack

object NativeBridge {
    init { System.loadLibrary("native") }

    external fun attach(pkg: String): Int
    external fun detach()
    external fun getModuleBase(name: String): Long
    external fun readInt(addr: Long): Int
    external fun readFloat(addr: Long): Float
    external fun readLong(addr: Long): Long
    external fun writeFloat(addr: Long, value: Float): Boolean
    external fun isCompromised(): Boolean
}
