package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class MyActivityDetailVO extends ActivityVO {

    private Boolean canEdit;

    private Boolean canSubmit;

    private Boolean canAudit;
}
