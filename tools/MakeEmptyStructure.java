import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPOutputStream;

/**
 * Writes an empty, air-only structure template (gzipped NBT) for GameTests.
 * Usage: java tools/MakeEmptyStructure.java <out.nbt> <sizeX> <sizeY> <sizeZ>
 */
public class MakeEmptyStructure {
    private static final int TAG_END = 0, TAG_INT = 3, TAG_STRING = 8, TAG_LIST = 9, TAG_COMPOUND = 10;
    private static final int DATA_VERSION_1_21_1 = 3955;

    public static void main(String[] args) throws IOException {
        int x = Integer.parseInt(args[1]), y = Integer.parseInt(args[2]), z = Integer.parseInt(args[3]);
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(args[0])))) {
            out.writeByte(TAG_COMPOUND);
            out.writeUTF("");

            out.writeByte(TAG_INT);
            out.writeUTF("DataVersion");
            out.writeInt(DATA_VERSION_1_21_1);

            out.writeByte(TAG_LIST);
            out.writeUTF("size");
            out.writeByte(TAG_INT);
            out.writeInt(3);
            out.writeInt(x);
            out.writeInt(y);
            out.writeInt(z);

            out.writeByte(TAG_LIST);
            out.writeUTF("palette");
            out.writeByte(TAG_COMPOUND);
            out.writeInt(1);
            out.writeByte(TAG_STRING);
            out.writeUTF("Name");
            out.writeUTF("minecraft:air");
            out.writeByte(TAG_END);

            out.writeByte(TAG_LIST);
            out.writeUTF("blocks");
            out.writeByte(TAG_END);
            out.writeInt(0);

            out.writeByte(TAG_LIST);
            out.writeUTF("entities");
            out.writeByte(TAG_END);
            out.writeInt(0);

            out.writeByte(TAG_END);
        }
    }
}
