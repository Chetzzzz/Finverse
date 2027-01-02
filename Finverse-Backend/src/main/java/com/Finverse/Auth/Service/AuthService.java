package com.Finverse.Auth.Service;

import com.Finverse.Auth.Dto.LoginRequest;
import com.Finverse.Auth.Dto.LoginResponse;
import com.Finverse.Auth.Dto.RegistrationRequest;
import com.Finverse.Auth.Dto.RegistrationResponse;
import com.Finverse.Exception.EmailAlreadyExistsException;
import com.Finverse.Ledger.Service.LedgerService;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Enums.Role;
import com.Finverse.User.Repository.UserRepository;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AuthService {

    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final JwtService jwtService;
    private final LedgerService ledgerService;

    public AuthService(PasswordEncoder passwordEncoder, UserRepository userRepository, WalletRepository walletRepository,
                       JwtService jwtService, LedgerService ledgerService) {

        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.walletRepository=walletRepository;
        this.jwtService=jwtService;
        this.ledgerService=ledgerService;
    }


@Transactional
    public RegistrationResponse register(RegistrationRequest request){

        if (userRepository.existsByEmail(request.getEmail())){
            throw new EmailAlreadyExistsException("Email already registered");
        }

        // Create User //
        User user = new User();

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.CUSTOMER);


       User savedUser =  userRepository.save(user);

        // Create Wallet //
        Wallet wallet = new Wallet();

        wallet.setUser(savedUser);
        wallet.setBalance(BigDecimal.ZERO);
        wallet.setCurrency("INR");
        wallet.setStatus("ACTIVE");

       Wallet savedWallet =  walletRepository.save(wallet);


        ledgerService.createWalletLedgerAccount(savedWallet);

        return new RegistrationResponse(
                "User registered successfully",
                user.getEmail()
        );

    }


    public LoginResponse login (LoginRequest request){

    User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(()->new BadCredentialsException("Invalid email or password"));

    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())){
        throw new BadCredentialsException("Invalid email or password");
    }

        String token = jwtService.generateToken(user.getEmail());

    return  new LoginResponse(
            "Login successful",
            user.getEmail(),
            user.getRole().name(),
            token
            );


    }


}
