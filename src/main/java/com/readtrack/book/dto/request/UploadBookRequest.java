package com.readtrack.book.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class UploadBookRequest {

    @Size(max = 255)
    private String title;

    @Size(max = 255)
    private String author;

    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;

}
