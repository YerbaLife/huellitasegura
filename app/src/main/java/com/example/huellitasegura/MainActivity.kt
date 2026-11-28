package com.example.huellitasegura

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import org.json.JSONObject

private val Verde = Color(0xFF236B55)
private val Fondo = Color(0xFFF7FBF8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                HuellitaSeguraApp()
            }
        }
    }
}

@Composable
fun HuellitaSeguraApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    var usuarioConectado by remember {
        mutableStateOf(auth.currentUser != null)
    }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            usuarioConectado = it.currentUser != null
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    if (usuarioConectado) {
        PantallaPrincipal(onCerrarSesion = { auth.signOut() })
    } else {
        PantallaAutenticacion(auth)
    }
}

@Composable
fun PantallaAutenticacion(auth: FirebaseAuth) {
    val contexto = LocalContext.current
    val webClientId = stringResource(R.string.default_web_client_id)

    var esRegistro by rememberSaveable { mutableStateOf(false) }
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    val opcionesGoogle = remember(webClientId) {
        GoogleSignInOptions.Builder(
            GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
    }

    val clienteGoogle = remember(opcionesGoogle) {
        GoogleSignIn.getClient(contexto, opcionesGoogle)
    }

    val lanzadorGoogle = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) {
            try {
                val cuenta = GoogleSignIn
                    .getSignedInAccountFromIntent(resultado.data)
                    .getResult(ApiException::class.java)

                val credencial = GoogleAuthProvider.getCredential(
                    cuenta.idToken,
                    null
                )

                auth.signInWithCredential(credencial)
                    .addOnCompleteListener { tarea ->
                        cargando = false
                        mensaje = if (tarea.isSuccessful) {
                            ""
                        } else {
                            tarea.exception?.localizedMessage
                                ?: "No se pudo iniciar sesión con Google."
                        }
                    }
            } catch (e: Exception) {
                cargando = false
                mensaje = "No se pudo iniciar sesión con Google."
            }
        } else {
            cargando = false
            mensaje = "Inicio de sesión cancelado."
        }
    }

    FondoAplicacion {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🐶 🐱", fontSize = 55.sp)
            Text(
                "HUELLITA SEGURA",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Verde
            )
            Text("Protegiendo a nuestros mejores amigos")

            Spacer(Modifier.height(25.dp))

            Text(
                if (esRegistro) "CREAR CUENTA" else "BIENVENIDO",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Verde
            )

            CampoTexto(
                "Correo electrónico",
                correo
            ) { correo = it }

            OutlinedTextField(
                value = contrasena,
                onValueChange = { contrasena = it },
                label = { Text("Contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp)
            )

            if (mensaje.isNotBlank()) {
                Text(mensaje, color = Color(0xFFB3261E))
            }

            BotonAccion(
                if (esRegistro) "CREAR CUENTA" else "INICIAR SESIÓN"
            ) {
                if (correo.isBlank() || contrasena.isBlank()) {
                    mensaje = "Escribe tu correo y contraseña."
                } else {
                    cargando = true
                    mensaje = ""

                    val tarea = if (esRegistro) {
                        auth.createUserWithEmailAndPassword(
                            correo.trim(), contrasena
                        )
                    } else {
                        auth.signInWithEmailAndPassword(
                            correo.trim(), contrasena
                        )
                    }

                    tarea.addOnCompleteListener {
                        cargando = false
                        if (!it.isSuccessful) {
                            mensaje = it.exception?.localizedMessage
                                ?: "No se pudo completar la operación."
                        }
                    }
                }
            }

            BotonAccion("CONTINUAR CON GOOGLE") {
                cargando = true
                mensaje = ""
                lanzadorGoogle.launch(clienteGoogle.signInIntent)
            }

            BotonAccion("CONTINUAR CON FACEBOOK") {
                mensaje = "Facebook todavía necesita configuración."
            }

            TextButton(
                onClick = {
                    esRegistro = !esRegistro
                    mensaje = ""
                }
            ) {
                Text(
                    if (esRegistro) {
                        "¿Ya tienes cuenta? Inicia sesión"
                    } else {
                        "¿No tienes cuenta? Regístrate"
                    },
                    color = Verde
                )
            }

            if (cargando) {
                CircularProgressIndicator(color = Verde)
            }
        }
    }
}

@Composable
fun PantallaPrincipal(onCerrarSesion: () -> Unit) {
    val contexto = LocalContext.current
    var pantalla by rememberSaveable { mutableStateOf("inicio") }
    var mensaje by remember { mutableStateOf("") }

    SonidosBienvenida()

    FondoAplicacion {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pantalla == "inicio") {
                Text("🐶 🐱", fontSize = 48.sp)
                Text(
                    "HUELLITA SEGURA",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = Verde
                )
                Text("Un hogar más seguro para nuestras mascotas")

                Spacer(Modifier.height(20.dp))

                MenuOpcion("🐾 REGISTRAR MASCOTA") {
                    pantalla = "registro"
                }
                MenuOpcion("🔎 MASCOTA PERDIDA") {
                    pantalla = "perdida"
                }
                MenuOpcion("🏡 ADOPTAR / DAR EN ADOPCIÓN") {
                    pantalla = "adopcion"
                }
                MenuOpcion("❤️ AYUDA ANIMAL") {
                    pantalla = "ayuda"
                }
                MenuOpcion("🏥 VETERINARIAS / EMERGENCIAS") {
                    pantalla = "veterinarias"
                }
                MenuOpcion("💉 VACUNAS Y DESPARASITACIÓN") {
                    pantalla = "vacunas"
                }
                MenuOpcion("👤 MI PERFIL") {
                    pantalla = "perfil"
                }

                Spacer(Modifier.height(15.dp))
                BotonAccion("CERRAR SESIÓN", onCerrarSesion)
            } else {
                when (pantalla) {
                    "registro" -> PantallaRegistro(
                        onGuardar = { datos ->
                            guardarTexto(
                                contexto,
                                "mascota_${System.currentTimeMillis()}",
                                datos
                            )
                            mensaje = "¡Mascota registrada correctamente!"
                            pantalla = "inicio"
                        },
                        onVolver = { pantalla = "inicio" }
                    )

                    "perdida" -> PantallaFormulario(
                        titulo = "MASCOTA PERDIDA",
                        campos = listOf(
                            "Nombre de la mascota",
                            "Tipo de mascota (perro o gato)",
                            "Edad",
                            "Último lugar donde fue vista",
                            "Número de contacto",
                            "Descripción"
                        ),
                        clave = "mascota_perdida",
                        onVolver = { pantalla = "inicio" }
                    )

                    "adopcion" -> PantallaFormulario(
                        titulo = "ADOPTAR / DAR EN ADOPCIÓN",
                        campos = listOf(
                            "Nombre de la mascota",
                            "Tipo de mascota (perro o gato)",
                            "Edad",
                            "Raza",
                            "Número de contacto",
                            "Descripción"
                        ),
                        clave = "adopcion",
                        onVolver = { pantalla = "inicio" }
                    )

                    "ayuda" -> PantallaFormulario(
                        titulo = "AYUDA ANIMAL",
                        campos = listOf(
                            "Nombre",
                            "Número de contacto",
                            "Ubicación",
                            "Tipo de ayuda que necesitas",
                            "Descripción"
                        ),
                        clave = "ayuda_animal",
                        onVolver = { pantalla = "inicio" }
                    )

                    "veterinarias" -> PantallaVeterinarias(
                        onVolver = { pantalla = "inicio" }
                    )

                    "vacunas" -> PantallaFormulario(
                        titulo = "VACUNAS Y DESPARASITACIÓN",
                        campos = listOf(
                            "Nombre de la mascota",
                            "Tipo de mascota (perro o gato)",
                            "Vacuna aplicada",
                            "Fecha de aplicación",
                            "Próxima fecha",
                            "Observaciones"
                        ),
                        clave = "vacunas",
                        onVolver = { pantalla = "inicio" }
                    )

                    "perfil" -> PantallaFormulario(
                        titulo = "MI PERFIL",
                        campos = listOf(
                            "Nombre completo",
                            "Correo electrónico",
                            "Número de teléfono",
                            "Ciudad"
                        ),
                        clave = "perfil",
                        onVolver = { pantalla = "inicio" }
                    )
                }
            }

            if (mensaje.isNotBlank()) {
                Text(
                    mensaje,
                    color = Verde,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
@Composable
fun PantallaRegistro(
    onGuardar: (Map<String, String>) -> Unit,
    onVolver: () -> Unit
) {
    val valores = remember {
        mutableStateMapOf<String, String>()
    }

    var tipo by rememberSaveable { mutableStateOf("Perro") }
    var sexo by rememberSaveable { mutableStateOf("Macho") }

    Text(
        "REGISTRAR MASCOTA",
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = Verde
    )

    CampoTexto(
        "Nombre de la mascota",
        valores["nombre"] ?: ""
    ) { valores["nombre"] = it }

    Text("Tipo de mascota", color = Verde)

    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(
            selected = tipo == "Perro",
            onClick = { tipo = "Perro" }
        )
        Text("🐶 Perro")

        RadioButton(
            selected = tipo == "Gato",
            onClick = { tipo = "Gato" }
        )
        Text("🐱 Gato")
    }

    CampoTexto("Edad", valores["edad"] ?: "") {
        valores["edad"] = it
    }

    CampoTexto("Raza", valores["raza"] ?: "") {
        valores["raza"] = it
    }

    Text("Sexo", color = Verde)

    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(
            selected = sexo == "Macho",
            onClick = { sexo = "Macho" }
        )
        Text("Macho")

        RadioButton(
            selected = sexo == "Hembra",
            onClick = { sexo = "Hembra" }
        )
        Text("Hembra")
    }

    CampoTexto(
        "Descripción",
        valores["descripcion"] ?: ""
    ) { valores["descripcion"] = it }

    Spacer(Modifier.height(12.dp))

    BotonAccion("GUARDAR MASCOTA") {
        if ((valores["nombre"] ?: "").isBlank()) {
            valores["nombre"] = ""
        } else {
            val datos = valores.toMutableMap()
            datos["tipo"] = tipo
            datos["sexo"] = sexo
            onGuardar(datos)
        }
    }

    BotonAccion("VOLVER AL MENÚ", onVolver)
}

@Composable
fun PantallaFormulario(
    titulo: String,
    campos: List<String>,
    clave: String,
    onVolver: () -> Unit
) {
    val contexto = LocalContext.current
    val valores = remember {
        mutableStateMapOf<String, String>()
    }

    var mensaje by remember { mutableStateOf("") }

    Text(
        titulo,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        color = Verde
    )

    campos.forEach { campo ->
        CampoTexto(
            etiqueta = campo,
            valor = valores[campo] ?: "",
            alCambiar = { nuevoValor ->
                valores[campo] = nuevoValor
            }
        )
    }

    if (mensaje.isNotBlank()) {
        Text(mensaje, color = Verde)
    }

    BotonAccion("GUARDAR INFORMACIÓN") {
        guardarTexto(
            contexto,
            clave,
            valores.toMap()
        )
        mensaje = "Información guardada correctamente."
    }

    BotonAccion("VOLVER AL MENÚ", onVolver)
}

@Composable
fun PantallaVeterinarias(onVolver: () -> Unit) {
    val contexto = LocalContext.current

    Text(
        "VETERINARIAS Y EMERGENCIAS",
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        color = Verde
    )

    Text(
        "Busca veterinarias cercanas y centros de atención para tu mascota.",
        modifier = Modifier.padding(12.dp)
    )

    BotonAccion("BUSCAR VETERINARIAS CERCANAS") {
        val uri = Uri.parse("geo:0,0?q=veterinarias")
        val intent = Intent(Intent.ACTION_VIEW, uri)

        if (intent.resolveActivity(contexto.packageManager) != null) {
            contexto.startActivity(intent)
        }
    }

    BotonAccion("VOLVER AL MENÚ", onVolver)
}

@Composable
fun CampoTexto(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )
}

@Composable
fun BotonAccion(
    texto: String,
    accion: () -> Unit
) {
    Button(
        onClick = accion,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Verde
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            texto,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
fun MenuOpcion(
    texto: String,
    accion: () -> Unit
) {
    Button(
        onClick = accion,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Verde
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            texto,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FondoAplicacion(
    contenido: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF7EF),
                        Fondo,
                        Color(0xFFDCEFE4)
                    )
                )
            )
    ) {
        contenido()
    }
}

fun guardarTexto(
    contexto: Context,
    clave: String,
    datos: Map<String, String>
) {
    val preferencias = contexto.getSharedPreferences(
        "huellita_segura",
        Context.MODE_PRIVATE
    )

    val objeto = JSONObject()

    datos.forEach { (campo, valor) ->
        objeto.put(campo, valor)
    }

    preferencias.edit()
        .putString(clave, objeto.toString())
        .apply()
}

@Composable
fun SonidosBienvenida() {
    val contexto = LocalContext.current

    LaunchedEffect(Unit) {
        var perro: MediaPlayer? = null
        var gato: MediaPlayer? = null

        try {
            perro = MediaPlayer.create(contexto, R.raw.perro)

            perro?.setOnCompletionListener {
                it.release()

                gato = MediaPlayer.create(contexto, R.raw.gato)

                gato?.setOnCompletionListener { reproductor ->
                    reproductor.release()
                }

                gato?.start()
            }

            perro?.start()
        } catch (e: Exception) {
            perro?.release()
            gato?.release()
        }
    }
}                           "Raza",
