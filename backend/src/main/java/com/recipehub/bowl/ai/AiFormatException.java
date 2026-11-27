package com.recipehub.bowl.ai;

/** Model trả về thứ không phải JSON kết quả hợp lệ. */
public class AiFormatException extends RuntimeException {

    public AiFormatException(String message) {
        super(message);
    }

    public AiFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
