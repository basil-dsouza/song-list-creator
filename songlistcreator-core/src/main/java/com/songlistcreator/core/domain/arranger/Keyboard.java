package com.songlistcreator.core.domain.arranger;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Keyboard {
    private Long id;
    private String manufacturer;
    private String model;
    private String series;
    private String referenceUrl;
    private String notes;
    private Date created;
    private Date modified;
}
