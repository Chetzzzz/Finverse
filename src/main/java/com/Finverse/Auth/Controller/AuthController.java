package com.Finverse.Auth.Controller;

import com.Finverse.Auth.Dto.LoginRequest;
import com.Finverse.Auth.Dto.LoginResponse;
import com.Finverse.Auth.Dto.RegistrationRequest;
import com.Finverse.Auth.Dto.RegistrationResponse;
import com.Finverse.Auth.Service.AuthService;
import com.Finverse.Auth.Service.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {


    private final AuthService authService;
    private JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService=jwtService;
    }


    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register (@Valid @RequestBody RegistrationRequest request){

        RegistrationResponse response = authService.register(request);

        return new ResponseEntity<>(response,HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login (@Valid @RequestBody LoginRequest request){

       LoginResponse response = authService.login(request);



        return new ResponseEntity<>(response,HttpStatus.OK);
    }




}
