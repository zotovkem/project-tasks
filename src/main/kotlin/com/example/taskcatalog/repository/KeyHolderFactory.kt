package com.example.taskcatalog.repository

import org.springframework.jdbc.support.KeyHolder



/**
 *@author Created by ZotovES on 01.04.2026
 */
interface KeyHolderFactory {
    fun newKeyHolder(): KeyHolder
}
