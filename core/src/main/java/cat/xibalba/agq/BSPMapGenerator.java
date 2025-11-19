package cat.xibalba.agq;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import java.util.Random;

public class BSPMapGenerator {
    // CONSTANTES
    private static final int MAP_WIDTH = 50;  // En tiles
    private static final int MAP_HEIGHT = 50;
    private static final int MIN_ROOM_SIZE = 6;  // En tiles
    private static final int MAX_DEPTH = 4;

    // REGLAS FÍSICAS (en tiles)
    private static final float JUMP_HEIGHT = 6f;
    private static final float JUMP_DISTANCE = 8f;
    private static final float SAFE_FALL = 12f;

    private final Random random;
    private final Array<Room> rooms;

    // Nodo BSP
    public static class BSPNode {
        Rectangle bounds;
        BSPNode left;
        BSPNode right;
        Room room;

        public BSPNode(Rectangle bounds) {
            this.bounds = bounds;
        }

        public boolean isLeaf() {
            return left == null && right == null;
        }
    }

    // Habitación
    public static class Room {
        Rectangle bounds;
        Array<Connection> connections;

        public Room(Rectangle bounds) {
            this.bounds = bounds;
            this.connections = new Array<>();
        }
    }

    // Conexión entre habitaciones
    public static class Connection {
        public enum Type {
            DOOR, DROP, LADDER, PLATFORMS
        }

        Rectangle bounds;
        Type type;
        Room targetRoom;

        public Connection(Rectangle bounds, Type type, Room target) {
            this.bounds = bounds;
            this.type = type;
            this.targetRoom = target;
        }
    }

    public BSPMapGenerator() {
        random = new Random();
        rooms = new Array<>();
    }

    public Array<Room> generate() {
        rooms.clear();
        Rectangle mapBounds = new Rectangle(0, 0, MAP_WIDTH, MAP_HEIGHT);
        BSPNode root = new BSPNode(mapBounds);

        splitNode(root, 0);
        createRooms(root);
        connectRooms(root);

        return rooms;
    }

    private void splitNode(BSPNode node, int depth) {
        if (depth >= MAX_DEPTH ||
            node.bounds.width < MIN_ROOM_SIZE * 2 ||
            node.bounds.height < MIN_ROOM_SIZE * 2) {
            return;
        }

        boolean splitHorizontal;
        if (node.bounds.width > node.bounds.height * 1.25f) {
            splitHorizontal = false;
        } else if (node.bounds.height > node.bounds.width * 1.25f) {
            splitHorizontal = true;
        } else {
            splitHorizontal = random.nextBoolean();
        }

        if (splitHorizontal) {
            float minY = node.bounds.y + MIN_ROOM_SIZE;
            float maxY = node.bounds.y + node.bounds.height - MIN_ROOM_SIZE;
            float splitY = minY + random.nextFloat() * (maxY - minY);

            node.left = new BSPNode(new Rectangle(
                node.bounds.x, splitY,
                node.bounds.width, node.bounds.y + node.bounds.height - splitY
            ));

            node.right = new BSPNode(new Rectangle(
                node.bounds.x, node.bounds.y,
                node.bounds.width, splitY - node.bounds.y
            ));
        } else {
            float minX = node.bounds.x + MIN_ROOM_SIZE;
            float maxX = node.bounds.x + node.bounds.width - MIN_ROOM_SIZE;
            float splitX = minX + random.nextFloat() * (maxX - minX);

            node.left = new BSPNode(new Rectangle(
                node.bounds.x, node.bounds.y,
                splitX - node.bounds.x, node.bounds.height
            ));

            node.right = new BSPNode(new Rectangle(
                splitX, node.bounds.y,
                node.bounds.x + node.bounds.width - splitX, node.bounds.height
            ));
        }

        splitNode(node.left, depth + 1);
        splitNode(node.right, depth + 1);
    }

    private void createRooms(BSPNode node) {
        if (node == null) return;

        if (node.isLeaf()) {
            float margin = 1;
            float roomWidth = node.bounds.width - margin * 2;
            float roomHeight = node.bounds.height - margin * 2;
            float roomX = node.bounds.x + margin;
            float roomY = node.bounds.y + margin;

            Rectangle roomBounds = new Rectangle(roomX, roomY, roomWidth, roomHeight);
            node.room = new Room(roomBounds);
            rooms.add(node.room);
        } else {
            createRooms(node.left);
            createRooms(node.right);
        }
    }

    private void connectRooms(BSPNode node) {
        if (node == null || node.isLeaf()) return;

        Array<Room> leftRooms = getRooms(node.left);
        Array<Room> rightRooms = getRooms(node.right);

        if (leftRooms.size > 0 && rightRooms.size > 0) {
            Room roomA = leftRooms.random();
            Room roomB = rightRooms.random();
            createConnection(roomA, roomB);
        }

        connectRooms(node.left);
        connectRooms(node.right);
    }

    private Array<Room> getRooms(BSPNode node) {
        Array<Room> result = new Array<>();
        if (node == null) return result;

        if (node.isLeaf() && node.room != null) {
            result.add(node.room);
        } else {
            result.addAll(getRooms(node.left));
            result.addAll(getRooms(node.right));
        }
        return result;
    }

    private void createConnection(Room roomA, Room roomB) {
        float centerAX = roomA.bounds.x + roomA.bounds.width / 2;
        float centerAY = roomA.bounds.y + roomA.bounds.height / 2;
        float centerBX = roomB.bounds.x + roomB.bounds.width / 2;
        float centerBY = roomB.bounds.y + roomB.bounds.height / 2;

        float horizontalDist = Math.abs(centerAX - centerBX);
        float verticalDist = Math.abs(centerAY - centerBY);

        Connection.Type connectionType;
        Rectangle connectionBounds;

        if (horizontalDist > verticalDist) {
            connectionType = Connection.Type.DOOR;
            float corridorY = Math.min(centerAY, centerBY);
            connectionBounds = new Rectangle(
                Math.min(centerAX, centerBX), corridorY,
                horizontalDist, 1
            );
        } else {
            if (verticalDist <= JUMP_HEIGHT) {
                connectionType = Connection.Type.PLATFORMS;
            } else if (verticalDist <= SAFE_FALL) {
                float rand = random.nextFloat();
                if (rand < 0.6f) {
                    connectionType = Connection.Type.LADDER;
                } else if (rand < 0.9f) {
                    connectionType = Connection.Type.PLATFORMS;
                } else {
                    connectionType = Connection.Type.DROP;
                }
            } else {
                connectionType = random.nextFloat() < 0.7f ?
                    Connection.Type.LADDER : Connection.Type.PLATFORMS;
            }

            float corridorX = Math.min(centerAX, centerBX);
            connectionBounds = new Rectangle(
                corridorX, Math.min(centerAY, centerBY),
                1, verticalDist
            );
        }

        Connection connAtoB = new Connection(connectionBounds, connectionType, roomB);
        Connection connBtoA = new Connection(connectionBounds, connectionType, roomA);

        roomA.connections.add(connAtoB);
        roomB.connections.add(connBtoA);
    }
}

