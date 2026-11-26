package com.ashenmajo.simplereader.data

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel

class BookViewModel: ViewModel() {
    val books= mutableStateListOf<Book>()
    fun addBook(book: Book){
        books.add(book)
    }
}
