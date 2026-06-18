package com.example.test_nodo.common.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T>{
    private Integer status;

    private String message;

    private T data;

    public static <T>ApiResponse<T> success( String message, T data){
        return ApiResponse.<T> builder().status(200)
                .data(data)
                .message(message)
                .build();
    }

    public static <T>ApiResponse<T> error(String message, int status){
        return ApiResponse.<T> builder().status(status)
                .message(message)
                .data(null)
                .build();
    }

}
