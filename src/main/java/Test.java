import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;

public class Test {

    public static void main(String[] args) {

        try {
            FileInputStream fs = new FileInputStream("/Users/B0226036/Desktop/attribute_onboarding.xlsx");

            System.out.println("✅ File opened successfully!");
            XSSFWorkbook workbook = new XSSFWorkbook(fs);
            System.out.println("Number of sheets in the workbook:"+ workbook.getNumberOfSheets());
            System.out.println("Sheets name in the workbook:"+ workbook.getSheetName(0));
            XSSFSheet sheet=workbook.getSheetAt(0);

            for (int i=0; i<sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                for (int j = 0; j < row.getLastCellNum(); j++) {
                    System.out.print(row.getCell(j) + "\t" );
                }

            }
    } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }}

