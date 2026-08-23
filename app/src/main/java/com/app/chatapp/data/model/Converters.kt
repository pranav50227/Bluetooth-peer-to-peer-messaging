package com.app.chatapp.data.model

import androidx.room.TypeConverter
import com.app.chatapp.domain.model.MessageType

class Converters {
    @TypeConverter
    fun fromMessageType(value: MessageType): String {
        return value.name
    }

    @TypeConverter
    fun toMessageType(value: String): MessageType {
        return MessageType.valueOf(value)
    }
}
