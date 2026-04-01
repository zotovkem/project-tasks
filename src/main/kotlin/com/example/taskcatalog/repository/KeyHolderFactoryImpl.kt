package com.example.taskcatalog.repository

import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.jdbc.support.KeyHolder
import org.springframework.stereotype.Component

@Component
class KeyHolderFactoryImpl: KeyHolderFactory {
    override fun newKeyHolder(): KeyHolder {
        return GeneratedKeyHolder()
    }
}
