package fr.emu129.infrastructure.lang.script;

/** Codes des balises et des actions SWF utilisées par les fichiers lang. */
final class SwfFormat {

    static final int HEADER_LENGTH = 8;
    static final int VERSION = 6;
    static final int LONG_TAG = 0x3F;
    static final int TAG_CODE_SHIFT = 6;

    static final int TAG_END = 0;
    static final int TAG_SHOW_FRAME = 1;
    static final int TAG_SET_BACKGROUND_COLOR = 9;
    static final int TAG_DO_ACTION = 12;

    static final int ACTION_END = 0x00;
    static final int ACTION_POP = 0x17;
    static final int ACTION_ADD = 0x47;
    static final int ACTION_GET_VARIABLE = 0x1C;
    static final int ACTION_SET_VARIABLE = 0x1D;
    static final int ACTION_CALL_FUNCTION = 0x3D;
    static final int ACTION_NEW_OBJECT = 0x40;
    static final int ACTION_INIT_ARRAY = 0x42;
    static final int ACTION_INIT_OBJECT = 0x43;
    static final int ACTION_GET_MEMBER = 0x4E;
    static final int ACTION_SET_MEMBER = 0x4F;
    static final int ACTION_CALL_METHOD = 0x52;
    static final int ACTION_CONSTANT_POOL = 0x88;
    static final int ACTION_PUSH = 0x96;
    /** Les actions à partir de ce code sont suivies d'une longueur sur 16 bits et de données. */
    static final int ACTION_WITH_DATA = 0x80;

    static final int PUSH_STRING = 0;
    static final int PUSH_FLOAT = 1;
    static final int PUSH_NULL = 2;
    static final int PUSH_UNDEFINED = 3;
    static final int PUSH_REGISTER = 4;
    static final int PUSH_BOOLEAN = 5;
    static final int PUSH_DOUBLE = 6;
    static final int PUSH_INTEGER = 7;
    static final int PUSH_CONSTANT8 = 8;
    static final int PUSH_CONSTANT16 = 9;

    /** Taille maximale des données d'une action (longueur sur 16 bits). */
    static final int MAX_ACTION_DATA = 0xFFFF;

    private SwfFormat() {
    }
}
