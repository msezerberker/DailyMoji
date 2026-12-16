package com.dailemoji

/** Built-in categories and named collections share one mutually exclusive source key. */
object EmojiSource {
    const val PREFIX="collection:"
    fun collection(name:String)=PREFIX+name
    fun isCollection(source:String)=source.startsWith(PREFIX)
    fun name(source:String)=source.removePrefix(PREFIX)
    fun options(groups:Map<String,Set<String>>)=groups.filterValues{it.isNotEmpty()}.keys.sorted().map(::collection)
    fun matches(source:String,category:String,symbol:String,groups:Map<String,Set<String>>):Boolean =
        if(isCollection(source)) symbol in groups[name(source)].orEmpty() else source.isEmpty()||category==source
    fun label(source:String,english:Boolean)= (if(english)"Collection: " else "Koleksiyon: ")+name(source)
}
