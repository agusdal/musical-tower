package io.github.escuela_tecnica_n35.entidades;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class Jugador extends Entidad {

    private int monedas;
    private Inventario inventario;
    private Item objetoActivo;

    private static final float OFFSET_SPRITE_Y = -45f;
    private static final float ANCHO_SPRITE = 340f;
    private static final float ALTO_SPRITE = 300f;

    private Texture kmdSheet;

    // Frames individuales (KMD.png: 3 columnas x 7 filas)
    private TextureRegion frameEstatico;

    private TextureRegion frameSaltoDerecha;
    private TextureRegion frameCaidaDerechaInicio;
    private TextureRegion frameCaidaDerechaEstatico;
    private TextureRegion frameDashDerecha;

    private TextureRegion frameSaltoIzquierda;
    private TextureRegion frameCaidaIzquierdaInicio;
    private TextureRegion frameCaidaIzquierdaEstatico;
    private TextureRegion frameDashIzquierda;

    // Animaciones de caminata
    private Animation<TextureRegion> animCaminarDerecha;
    private Animation<TextureRegion> animCaminarIzquierda;

    private float stateTime = 0f;
    private float tiempoCaida = 0f;

    // Estados
    private boolean moviendose = false;
    private boolean mirandoIzquierda = false;
    private boolean enElPiso = true;
    private float velocidadY = 0f;
    private boolean haciendoDash = false;
    private int direccionDash = 1;

    private Ataque ataqueNormal;
    private Ataque ataquePogo;

    private static final float FUERZA_POGO_INICIAL = 500f;
    private static final float VELOCIDAD_DASH_INICIAL = 900f;
    private static final float ANCHO_ATAQUE_INICIAL = 140f;
    private static final float ALTO_ATAQUE_INICIAL = 140f;
    private static final float COOLDOWN_ATAQUE_INICIAL = 0.40f;
    private static final float COOLDOWN_ATAQUE_MINIMO = 0.10f;

    private float fuerzaPogo = FUERZA_POGO_INICIAL;
    private float velocidadDash = VELOCIDAD_DASH_INICIAL;

    private static final int CARGAS_MAXIMAS_POCIMA = 3;
    private static final int CURACION_POCIMA = 30;

    private int cargasPocima = CARGAS_MAXIMAS_POCIMA;

    private TextureRegion obtenerFramePorNumero(TextureRegion[][] grilla, int numeroFrame) {
        int indice = numeroFrame - 1;
        int fila = indice / 3;
        int col = indice % 3;
        return grilla[fila][col];
    }

    public Jugador(String nombre, Posicion posicion, int vidaMax, float velocidad, int daño) {
        super(nombre, posicion, vidaMax, velocidad, daño);

        this.monedas = 0;
        this.inventario = new Inventario();

        ataqueNormal = new Ataque(
            "Ataque normal",
            daño,
            ANCHO_ATAQUE_INICIAL,
            ALTO_ATAQUE_INICIAL,
            COOLDOWN_ATAQUE_INICIAL
        );

        ataquePogo = new Ataque(
            "Pogo",
            daño,
            100f,
            100f,
            0.25f
        );

        agregarAtaque(ataqueNormal);
        agregarAtaque(ataquePogo);

        kmdSheet = new Texture("KMD.png");
        int KMD_COLS = 3;
        int KMD_ROWS = 7;

        TextureRegion[][] tmp = TextureRegion.split(
            kmdSheet,
            kmdSheet.getWidth() / KMD_COLS,
            kmdSheet.getHeight() / KMD_ROWS
        );

        // 1: estático
        frameEstatico = obtenerFramePorNumero(tmp, 1);

        // 2 a 6: caminar hacia la derecha
        TextureRegion[] framesDerecha = new TextureRegion[5];
        for (int i = 0; i < 5; i++) {
            framesDerecha[i] = obtenerFramePorNumero(tmp, 2 + i);
        }
        animCaminarDerecha = new Animation<TextureRegion>(0.09f, framesDerecha);

        // 7: saltar hacia la derecha
        frameSaltoDerecha = obtenerFramePorNumero(tmp, 7);

        // 8 y 9: caída post salto hacia la derecha
        frameCaidaDerechaInicio = obtenerFramePorNumero(tmp, 8);
        frameCaidaDerechaEstatico = obtenerFramePorNumero(tmp, 9);

        // 10 a 14: caminar hacia la izquierda
        TextureRegion[] framesIzquierda = new TextureRegion[5];
        for (int i = 0; i < 5; i++) {
            framesIzquierda[i] = obtenerFramePorNumero(tmp, 10 + i);
        }
        animCaminarIzquierda = new Animation<TextureRegion>(0.09f, framesIzquierda);

        // 15: saltar hacia la izquierda
        frameSaltoIzquierda = obtenerFramePorNumero(tmp, 15);

        // 16 y 17: caída post salto hacia la izquierda
        frameCaidaIzquierdaInicio = obtenerFramePorNumero(tmp, 16);
        frameCaidaIzquierdaEstatico = obtenerFramePorNumero(tmp, 17);

        // 18: dash hacia la derecha | 19: dash hacia la izquierda
        frameDashDerecha = obtenerFramePorNumero(tmp, 18);
        frameDashIzquierda = obtenerFramePorNumero(tmp, 19);
    }

    public void setEstado(boolean moviendose, boolean mirandoIzquierda, boolean enElPiso, float velocidadY) {
        setEstado(moviendose, mirandoIzquierda, enElPiso, velocidadY, false, mirandoIzquierda ? -1 : 1);
    }

    public void setEstado(
        boolean moviendose,
        boolean mirandoIzquierda,
        boolean enElPiso,
        float velocidadY,
        boolean haciendoDash,
        int direccionDash) {

        if (this.enElPiso != enElPiso
            || this.mirandoIzquierda != mirandoIzquierda
            || this.haciendoDash != haciendoDash) {
            stateTime = 0f;
            tiempoCaida = 0f;
        }

        this.moviendose = moviendose;
        this.mirandoIzquierda = mirandoIzquierda;
        this.enElPiso = enElPiso;
        this.velocidadY = velocidadY;
        this.haciendoDash = haciendoDash;
        this.direccionDash = direccionDash;
    }

    public void render(SpriteBatch batch, float delta) {
        TextureRegion frameActual;

        if (haciendoDash) {
            tiempoCaida = 0f;
            boolean dashIzquierda = (direccionDash < 0) || (direccionDash == 0 && mirandoIzquierda);
            frameActual = dashIzquierda ? frameDashIzquierda : frameDashDerecha;
        } else if (!enElPiso) {
            if (velocidadY >= 0) {
                tiempoCaida = 0f;
                frameActual = mirandoIzquierda ? frameSaltoIzquierda : frameSaltoDerecha;
            } else {
                tiempoCaida += delta;
                if (tiempoCaida < 0.3f) {
                    frameActual = mirandoIzquierda ? frameCaidaIzquierdaInicio : frameCaidaDerechaInicio;
                } else {
                    frameActual = mirandoIzquierda ? frameCaidaIzquierdaEstatico : frameCaidaDerechaEstatico;
                }
            }
        } else if (moviendose) {
            stateTime += delta;
            if (mirandoIzquierda) {
                frameActual = animCaminarIzquierda.getKeyFrame(stateTime, true);
            } else {
                frameActual = animCaminarDerecha.getKeyFrame(stateTime, true);
            }
        } else {
            stateTime = 0f;
            tiempoCaida = 0f;
            frameActual = frameEstatico;
        }

        batch.draw(
            frameActual,
            getPosicion().getX(),
            getPosicion().getY() + OFFSET_SPRITE_Y,
            ANCHO_SPRITE,
            ALTO_SPRITE
        );
    }

    public void dispose() {
        if (kmdSheet != null) {
            kmdSheet.dispose();
        }
    }

    //----------------------------\/POCIMA CURATIVA\/-----------------------------

    public int getCargasPocima() {
        return cargasPocima;
    }

    public void recargarPocima() {
        cargasPocima = CARGAS_MAXIMAS_POCIMA;
    }

    public void usarPocima() {
        if (cargasPocima > 0 && curar(CURACION_POCIMA)) {
            cargasPocima--;
        }
    }

    //----------------------------/\POCIMA CURATIVA/\-----------------------------

	//----------------------------\/EFECTOS ATAQUES\/-----------------------------

	public Ataque getAtaqueNormal() {

	    return ataqueNormal;
	}


	public Ataque getAtaquePogo() {

	    return ataquePogo;
	}

	public float getFuerzaPogo() {
	    return fuerzaPogo;
	}

	public float getVelocidadDash() {
	    return velocidadDash;
	}

	//----------------------------/\EFECTOS ATAQUES/\-----------------------------

	//----------------------------\/MONEDAS\/-----------------------------

	public int agarrarMonedas(int monedasGanadas) {
		return monedas += monedasGanadas;
	}

	public int getMonedas() {
		return monedas;
	}

	public boolean gastarMonedas(int cantidad) {

	    // Una compra inválida no se realiza.
	    if (cantidad <= 0) {
	        return false;
	    }


	    // No alcanza el dinero.
	    if (monedas < cantidad) {
	        return false;
	    }


	    monedas -= cantidad;

	    return true;
	}

	//----------------------------/\MONEDAS/\-----------------------------

	//----------------------------\/OBJETO ACTIVO\/-----------------------------

	public Item getObjetoActivo() {
		return objetoActivo;
	}

	//----------------------------/\OBJETO ACTIVO/\-----------------------------

	//----------------------------\/INVENTARIO\/-----------------------------

	public Inventario getInventario() {
		return inventario;
	}

	//----------------------------/\INVENTARIO/\-----------------------------

	// -------------------- SPRITE VISUAL --------------------

	public float getSpriteX() {
	    return getPosicion().getX();
	}

	public float getSpriteY() {
	    return getPosicion().getY() + OFFSET_SPRITE_Y;
	}

	public float getAnchoSprite() {
	    return ANCHO_SPRITE;
	}

	public float getAltoSprite() {
	    return ALTO_SPRITE;
	}


	// --------------------------------------------------
	// REINICIAR JUGADOR
	// --------------------------------------------------

	//----------------------------\/MUERTE\/-----------------------------

	public void reiniciarJugador(
	        float xInicial,
	        float yInicial,
	        int vidaMaxInicial) {

	    // Restauramos la vida.
	    reiniciarVida(vidaMaxInicial);

	    // Volvemos a la posición inicial.
	    getPosicion().setX(xInicial);
	    getPosicion().setY(yInicial);


	    setVelocidad(250f);

	    ataqueNormal = new Ataque(
	        "Ataque normal",
	        7,
	        ANCHO_ATAQUE_INICIAL,
	        ALTO_ATAQUE_INICIAL,
	        COOLDOWN_ATAQUE_INICIAL
	    );

	    ataquePogo = new Ataque(
	        "Pogo",
	        7,
	        100f,
	        100f,
	        0.25f
	    );

	    ataques.clear();

	    agregarAtaque(ataqueNormal);
	    agregarAtaque(ataquePogo);


	    // Reiniciamos las monedas.
	    monedas = 0;

	    // Reiniciamos inventario y objeto activo.
	    inventario = new Inventario();

	    fuerzaPogo = FUERZA_POGO_INICIAL;
	    velocidadDash = VELOCIDAD_DASH_INICIAL;

	    ataqueNormal.setHitbox(new Hitbox(
	        ANCHO_ATAQUE_INICIAL,
	        ALTO_ATAQUE_INICIAL,
	        0f,
	        0f
	    ));

	    ataqueNormal.setCooldown(COOLDOWN_ATAQUE_INICIAL);

	    objetoActivo = null;

	    // Reiniciamos estados de animación.
	    stateTime = 0f;
	    tiempoCaida = 0f;

	    moviendose = false;
	    mirandoIzquierda = false;
	    enElPiso = true;
	    velocidadY = 0f;
	}

	//----------------------------/\MUERTE/\-----------------------------

    public void recogerItem(Item item) {
        inventario.agregarItem(item);
        aplicarEfectoItem(item);

        // Mensaje por consola con los detalles del ítem
        System.out.println("¡Ítem adquirido: " + item.getNombre() + "!");
        System.out.println("Descripción: " + item.getDescripcion());
        System.out.println("Efecto aplicado: " + item.getModificador() + " (" + item.getValor() + ")");
    }

    private void aplicarEfectoItem(Item item) {

	    switch (item.getModificador()) {

	        case VIDA_MAX:

	            aumentarVidaMax(
	                (int) item.getValor()
	            );

	            break;


	        case VELOCIDAD:

	            setVelocidad(
	                getVelocidad() + item.getValor()
	            );

	            break;

	        case DAÑO_ATAQUE:

	            getAtaqueNormal().aumentarDaño(
	                (int) item.getValor()
	            );

	            break;

	        case FUERZA_POGO:

	            fuerzaPogo += item.getValor();

	            break;

	        case VELOCIDAD_DASH:

	            velocidadDash += item.getValor();

	            break;

	        case ANCHO_ATAQUE:

	            ataqueNormal.getHitbox().ampliar(item.getValor(), 0f);

	            break;

	        case ALTO_ATAQUE:

	            ataqueNormal.getHitbox().ampliar(0f, item.getValor());

	            break;

	        case COOLDOWN_ATAQUE:

	            ataqueNormal.setCooldown(Math.max(
	                COOLDOWN_ATAQUE_MINIMO,
	                ataqueNormal.getCooldown() - Math.abs(item.getValor())
	            ));

	            break;

	        default:

	            break;
	    }
	}
}
