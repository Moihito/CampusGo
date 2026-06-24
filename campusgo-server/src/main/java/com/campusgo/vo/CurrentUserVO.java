package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserVO {

    private Long id;

    private String username;

    private String realName;

    private String studentNo;

    private String email;

    private String avatar;

    private List<String> roles;
}
