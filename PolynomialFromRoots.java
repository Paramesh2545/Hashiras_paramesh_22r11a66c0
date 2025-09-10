import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.*;

public class PolynomialFromRoots {
    
    static class Point {
        BigInteger x;
        BigInteger y;
        
        Point(BigInteger x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
        
        @Override
        public String toString() {
            return "(" + x + ", " + y + ")";
        }
    }
    
    public static void main(String[] args) {
        // Check if filename is provided as command line argument
        if (args.length == 0) {
            System.err.println("Usage: java HashiraAssignment <json_file_path>");
            System.err.println("Example: java HashiraAssignment input.json");
            System.exit(1);
        }
        
        String filename = args[0];
        
        try {
            // Read JSON content from file
            String jsonContent = readFile(filename);
            
            // Solve and display result
            BigInteger secret = solve(jsonContent);
            System.out.println("Secret: " + secret);
            
        } catch (Exception e) {
            System.err.println("Error processing file '" + filename + "': " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
    
    public static BigInteger solve(String jsonInput) {
        List<Point> points = parseAndDecodePoints(jsonInput);
        
        int k = extractKValue(jsonInput);
        
        // Take first k points for interpolation
        List<Point> selectedPoints = points.subList(0, k);
        
        return findSecret(selectedPoints);
    }
    
    private static int extractKValue(String jsonInput) {
        // Extract k value using regex
        Pattern pattern = Pattern.compile("\"k\"\\s*:\\s*(\\d+)");
        Matcher matcher = pattern.matcher(jsonInput);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new RuntimeException("Could not find k value in JSON");
    }
    
    private static List<Point> parseAndDecodePoints(String jsonInput) {
        List<Point> points = new ArrayList<>();
        
        String cleanJson = jsonInput.replaceAll("\\s+", "");
        
        Pattern pointPattern = Pattern.compile("\"(\\d+)\":\\{\"base\":\"(\\d+)\",\"value\":\"([^\"]+)\"\\}");
        Matcher matcher = pointPattern.matcher(cleanJson);
        
        while (matcher.find()) {
            // Extract x, base, and value
            BigInteger x = new BigInteger(matcher.group(1));
            int base = Integer.parseInt(matcher.group(2));
            String value = matcher.group(3);
            
            // Decode y coordinate from the given base
            BigInteger y = decodeFromBase(value, base);
            
            points.add(new Point(x, y));
        }
        
        // Sort points by x coordinate for consistency
        points.sort((p1, p2) -> p1.x.compareTo(p2.x));
        
        return points;
    }
    
    private static BigInteger decodeFromBase(String value, int base) {
        // Handle different bases including those with letters (hex, etc.)
        BigInteger result = BigInteger.ZERO;
        BigInteger baseBI = BigInteger.valueOf(base);
        
        for (char c : value.toCharArray()) {
            result = result.multiply(baseBI);
            
            int digit;
            if (c >= '0' && c <= '9') {
                digit = c - '0';
            } else if (c >= 'a' && c <= 'z') {
                digit = c - 'a' + 10;
            } else if (c >= 'A' && c <= 'Z') {
                digit = c - 'A' + 10;
            } else {
                throw new IllegalArgumentException("Invalid character in value: " + c);
            }
            
            if (digit >= base) {
                throw new IllegalArgumentException("Digit " + digit + " is invalid for base " + base);
            }
            
            result = result.add(BigInteger.valueOf(digit));
        }
        
        return result;
    }
    
    // Lagrange interpolation algorithm to reconstruct the polynomial and find f(0)
    private static BigInteger performLagrangeInterpolation(List<Coordinate> coordinates) {
        BigInteger secretValue = BigInteger.ZERO;
        int pointCount = coordinates.size();
        
        for (int i = 0; i < pointCount; i++) {
            BigInteger xi = coordinates.get(i).getX();
            BigInteger yi = coordinates.get(i).getY();
            
            // Calculate the Lagrange basis polynomial L_i(0)
            BigInteger numeratorProduct = BigInteger.ONE;
            BigInteger denominatorProduct = BigInteger.ONE;
            
            for (int j = 0; j < pointCount; j++) {
                if (i != j) {
                    BigInteger xj = coordinates.get(j).getX();
                    // For evaluation at x=0: numerator *= (0 - xj) = -xj
                    numeratorProduct = numeratorProduct.multiply(xj.negate());
                    // denominator *= (xi - xj)
                    denominatorProduct = denominatorProduct.multiply(xi.subtract(xj));
                }
            }
            
            // Calculate contribution: yi * L_i(0) = yi * (numerator / denominator)
            BigInteger contribution = yi.multiply(numeratorProduct).divide(denominatorProduct);
            secretValue = secretValue.add(contribution);
        }
        
        return secretValue;
    }
    
    // File loading utility with proper exception handling
    public static String loadJsonFromFile(String filePath) throws IOException {
        try {
            byte[] fileBytes = Files.readAllBytes(Paths.get(filePath));
            return new String(fileBytes, "UTF-8");
        } catch (IOException e) {
            throw new IOException("Failed to read file: " + filePath, e);
        }
    }
}