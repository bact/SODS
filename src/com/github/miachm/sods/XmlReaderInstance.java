package com.github.miachm.sods;

interface XmlReaderInstance {
    String CHARACTERS = "characters";

    boolean hasNext();

    /** The next element with one of the names, any element when called without names. */
    XmlReaderInstance nextElement(String... name);

    String getAttribValue(String name);
    String getContent();
    String getTag();
}
