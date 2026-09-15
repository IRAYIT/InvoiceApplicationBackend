package com.ikonicit.invoice.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClientContactDTO {

    private Long id;

    private Long clientId;

    private String firstName;

    private String lastName;

    private String email;

    private String phone;

    private String phoneMobile;

    private String phoneHome;
}