package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl;

public record DisplaySettings(int rows, int columns, int xOffset, int yOffset, int width, int height) {
    public int[][][] build() {
        int[][][] positions = new int[rows][columns][2];
        int x = xOffset, y = yOffset;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                positions[row][column][0] = x;
                positions[row][column][1] = y;
                x += width;
            }
            x = xOffset;
            y += height;
        }
        return positions;
    }
}
