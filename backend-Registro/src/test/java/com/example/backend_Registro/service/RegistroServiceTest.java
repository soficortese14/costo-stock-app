package com.example.backend_Registro.service;

import com.example.backend_Registro.dto.RegistroCompradorRequestDTO;
import com.example.backend_Registro.dto.RegistroProveedorRequestDTO;
import com.example.backend_Registro.model.Comprador;
import com.example.backend_Registro.model.Proveedor;
import com.example.backend_Registro.repository.CompradorRepository;
import com.example.backend_Registro.repository.ProveedorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RegistroServiceTest {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private CompradorRepository compradorRepository;
    private ProveedorRepository proveedorRepository;
    private EmailValidationService emailValidationService;
    private RegistroService registroService;

    @BeforeEach
    void preparar() {
        compradorRepository = mock(CompradorRepository.class);
        proveedorRepository = mock(ProveedorRepository.class);
        emailValidationService = mock(EmailValidationService.class);
        registroService = new RegistroService(
                compradorRepository,
                proveedorRepository,
                emailValidationService
        );
    }

    @Test
    void registraCompradorConDatosNormalizados() {
        when(compradorRepository.existsByEmail("ana@example.com")).thenReturn(false);
        when(compradorRepository.save(any(Comprador.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Comprador creado = registroService.registrarComprador(
                new RegistroCompradorRequestDTO(
                        " Ana Pérez ",
                        " Ana@Example.com ",
                        " 912345678 ",
                        "Clave123",
                        true
                )
        );

        assertEquals("Ana Pérez", creado.getNombre());
        assertEquals("ana@example.com", creado.getEmail());
        assertEquals("912345678", creado.getNumero());
        assertNotEquals("Clave123", creado.getPassword());
        assertTrue(passwordEncoder.matches("Clave123", creado.getPassword()));
        verify(emailValidationService).validarCorreo("ana@example.com");
        verify(compradorRepository).save(creado);
    }

    @Test
    void noRegistraCompradorSiElCorreoNoEsValido() {
        when(compradorRepository.existsByEmail("ana@example.com")).thenReturn(false);
        doThrow(new IllegalArgumentException("Correo no válido"))
                .when(emailValidationService).validarCorreo("ana@example.com");

        assertThrows(
                IllegalArgumentException.class,
                () -> registroService.registrarComprador(
                        new RegistroCompradorRequestDTO(
                                "Ana Pérez",
                                "Ana@Example.com",
                                "912345678",
                                "Clave123",
                                true
                        )
                )
        );

        verify(compradorRepository, never()).save(any(Comprador.class));
    }

    @Test
    void rechazaCompradorConCorreoExistente() {
        when(compradorRepository.existsByEmail("ana@example.com")).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> registroService.registrarComprador(
                        new RegistroCompradorRequestDTO(
                                "Ana Pérez",
                                "Ana@Example.com",
                                "912345678",
                                "Clave123",
                                true
                        )
                )
        );

        assertEquals("Este correo electrónico ya está registrado.", error.getMessage());
        verify(compradorRepository, never()).save(any(Comprador.class));
    }

    @Test
    void registraProveedorConDatosNormalizados() {
        when(proveedorRepository.existsByRut("12345678-9")).thenReturn(false);
        when(proveedorRepository.existsByEmail("empresa@example.com")).thenReturn(false);
        when(proveedorRepository.save(any(Proveedor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Proveedor creado = registroService.registrarProveedor(
                new RegistroProveedorRequestDTO(
                        " 12345678-9 ",
                        " Proveedor ",
                        " Empresa@Example.com ",
                        "Clave1234",
                        " Empresa SpA ",
                        " Alimentos ",
                        " Santiago ",
                        " 912345678 "
                )
        );

        assertEquals("12345678-9", creado.getRut());
        assertEquals("Proveedor", creado.getNombre());
        assertEquals("empresa@example.com", creado.getEmail());
        assertEquals("Empresa SpA", creado.getRazonSocial());
        assertEquals("Alimentos", creado.getGiro());
        assertEquals("Santiago", creado.getComuna());
        assertEquals("912345678", creado.getTelefono());
        assertNotEquals("Clave1234", creado.getPassword());
        assertTrue(passwordEncoder.matches("Clave1234", creado.getPassword()));
        verify(emailValidationService).validarCorreo("empresa@example.com");
        verify(proveedorRepository).save(creado);
    }

    @Test
    void noRegistraProveedorSiElCorreoNoEsValido() {
        when(proveedorRepository.existsByRut("12345678-9")).thenReturn(false);
        when(proveedorRepository.existsByEmail("empresa@example.com")).thenReturn(false);
        doThrow(new IllegalArgumentException("Correo no válido"))
                .when(emailValidationService).validarCorreo("empresa@example.com");

        assertThrows(
                IllegalArgumentException.class,
                () -> registroService.registrarProveedor(
                        new RegistroProveedorRequestDTO(
                                "12345678-9",
                                "Proveedor",
                                "Empresa@Example.com",
                                "Clave1234",
                                "Empresa SpA",
                                "Alimentos",
                                "Santiago",
                                "912345678"
                        )
                )
        );

        verify(proveedorRepository, never()).save(any(Proveedor.class));
    }

    @Test
    void rechazaProveedorConRutExistente() {
        when(proveedorRepository.existsByRut("12345678-9")).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> registroService.registrarProveedor(
                        new RegistroProveedorRequestDTO(
                                "12345678-9",
                                "Proveedor",
                                "empresa@example.com",
                                "Clave1234",
                                "Empresa SpA",
                                "Alimentos",
                                "Santiago",
                                "912345678"
                        )
                )
        );

        assertEquals("El RUT ya se encuentra registrado.", error.getMessage());
        verify(proveedorRepository, never()).save(any(Proveedor.class));
    }

    @Test
    void rechazaProveedorConCorreoExistente() {
        when(proveedorRepository.existsByRut("12345678-9")).thenReturn(false);
        when(proveedorRepository.existsByEmail("empresa@example.com")).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> registroService.registrarProveedor(
                        new RegistroProveedorRequestDTO(
                                "12345678-9",
                                "Proveedor",
                                "Empresa@Example.com",
                                "Clave1234",
                                "Empresa SpA",
                                "Alimentos",
                                "Santiago",
                                "912345678"
                        )
                )
        );

        assertEquals("El correo de empresa ya está registrado.", error.getMessage());
        verify(proveedorRepository, never()).save(any(Proveedor.class));
    }
}
