package com.example.aikb.doc.mq;

public final class DocumentMqConstant {

    public static final String TOPIC_DOC_PROCESS = "doc_process";
    public static final String TAG_UPLOADED = "uploaded";
    public static final String TAG_REBUILD = "rebuild";
    public static final String DESTINATION_UPLOADED = TOPIC_DOC_PROCESS + ":" + TAG_UPLOADED;
    public static final String DESTINATION_REBUILD = TOPIC_DOC_PROCESS + ":" + TAG_REBUILD;

    private DocumentMqConstant() {
    }
}
