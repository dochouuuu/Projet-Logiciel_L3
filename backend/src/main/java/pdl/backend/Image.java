package pdl.backend;

import java.util.List;
import java.util.ArrayList;

public class Image {
  private static Long count = Long.valueOf(0);
  private Long id;
  private String name;
  private byte[] data;
  private String type;
  private int width;
  private int height;
  private List<String> keywords;
  private int[] gradientDescriptor;
  private int[][] hueSatDescriptor;
  private int[][][] rgbDescriptor;

  public Image(final String name, final byte[] data) {
    id = count++;
    this.name = name;
    this.data = data;
  }

  public Image(final String name, final byte[] data, String type, int width, int height, List<String> keywords) {
    id = count++;
    this.name = name;
    this.data = data;
    this.type = type;
    this.width = width;
    this.height = height;
    this.keywords = keywords != null ? new ArrayList<>(keywords) : new ArrayList<>();
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(final String name) {
    this.name = name;
  }

  public byte[] getData() {
    return data;
  }

  public void setId(long id) {
    this.id = id;
    if (id >= count) {
      count = id + 1;
    }
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public int getWidth() {
    return width;
  }

  public void setWidth(int width) {
    this.width = width;
  }

  public int getHeight() {
    return height;
  }

  public void setHeight(int height) {
    this.height = height;
  }

  public List<String> getKeywords() {
    return keywords;
  }

  public void setKeywords(List<String> keywords) {
    this.keywords = keywords;
  }

  public int[] getGradientDescriptor() {
    return gradientDescriptor;
  }

  public void setGradientDescriptor(int[] gradientDescriptor) {
    this.gradientDescriptor = gradientDescriptor;
  }

  public int[][] getHueSatDescriptor() {
    return hueSatDescriptor;
  }

  public void setHueSatDescriptor(int[][] hueSatDescriptor) {
    this.hueSatDescriptor = hueSatDescriptor;
  }

  public int[][][] getRgbDescriptor() {
    return rgbDescriptor;
  }

  public void setRgbDescriptor(int[][][] rgbDescriptor) {
    this.rgbDescriptor = rgbDescriptor;
  }

}