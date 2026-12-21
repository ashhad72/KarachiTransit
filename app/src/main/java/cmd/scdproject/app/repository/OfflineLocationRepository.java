package cmd.scdproject.app.repository;

import cmd.scdproject.app.models.GeocodingResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Offline autocomplete locations generated from the KarachiTransit routes dataset. */
public final class OfflineLocationRepository {

    private static final List<GeocodingResult> LOCATIONS = new ArrayList<>();

    static {
        LOCATIONS.add(new GeocodingResult("2 Minute Chowrangi", 24.9985140, 67.0651360));
        LOCATIONS.add(new GeocodingResult("26th Street", 24.7903980, 67.0659150));
        LOCATIONS.add(new GeocodingResult("89 Chowrangi", 24.8467650, 67.2059140));
        LOCATIONS.add(new GeocodingResult("Abdullah Chowk (Surjani Town)", 25.0235500, 67.0636460));
        LOCATIONS.add(new GeocodingResult("Abdullah College (Abdullah Chowrangi)", 24.9286990, 67.0253960));
        LOCATIONS.add(new GeocodingResult("Abdullah Goth", 24.8643760, 67.2848390));
        LOCATIONS.add(new GeocodingResult("Abdullah Shah Ghazi", 24.8116170, 67.0320010));
        LOCATIONS.add(new GeocodingResult("Aga Khan Hospital", 24.8928040, 67.0750980));
        LOCATIONS.add(new GeocodingResult("Agra Taj Colony", 24.8763540, 66.9881030));
        LOCATIONS.add(new GeocodingResult("Ahsanabad", 25.0010660, 67.1126430));
        LOCATIONS.add(new GeocodingResult("Airport", 24.8861180, 67.1440850));
        LOCATIONS.add(new GeocodingResult("Akhtar Colony", 24.8345370, 67.0725500));
        LOCATIONS.add(new GeocodingResult("Al-Asif Square", 24.9488260, 67.0909510));
        LOCATIONS.add(new GeocodingResult("Allah Wali Chowrangi", 24.8643460, 67.3499080));
        LOCATIONS.add(new GeocodingResult("Allahwala Chowk", 24.9481330, 67.1862550));
        LOCATIONS.add(new GeocodingResult("Annu Bhai Park (Baqai)", 24.9169220, 67.0312910));
        LOCATIONS.add(new GeocodingResult("Army Public School", 24.8600780, 67.0386020));
        LOCATIONS.add(new GeocodingResult("Arts Council", 24.8529140, 67.0211850));
        LOCATIONS.add(new GeocodingResult("Askari 5", 24.9429310, 67.1831530));
        LOCATIONS.add(new GeocodingResult("Ayesha Manzil", 24.9276790, 67.0640160));
        LOCATIONS.add(new GeocodingResult("Babar Market", 24.8417080, 67.1911550));
        LOCATIONS.add(new GeocodingResult("Bahria Complex", 24.8449520, 66.9950860));
        LOCATIONS.add(new GeocodingResult("Bahria Complex 3", 24.8442580, 67.0033710));
        LOCATIONS.add(new GeocodingResult("Bahria Town Karachi", 24.9946760, 67.3242030));
        LOCATIONS.add(new GeocodingResult("Bahria University", 24.8932780, 67.0881820));
        LOCATIONS.add(new GeocodingResult("Baldia", 24.9058430, 66.9621940));
        LOCATIONS.add(new GeocodingResult("Baloch Colony", 24.8672950, 67.0827610));
        LOCATIONS.add(new GeocodingResult("Baqai University", 24.9876760, 67.2138850));
        LOCATIONS.add(new GeocodingResult("Bhains Colony Mor", 24.8559010, 67.2584870));
        LOCATIONS.add(new GeocodingResult("Bihar Colony", 24.8731920, 66.9871710));
        LOCATIONS.add(new GeocodingResult("Bilawal Chowrangi", 24.8155220, 67.0205450));
        LOCATIONS.add(new GeocodingResult("Board Office", 24.9266200, 67.0332480));
        LOCATIONS.add(new GeocodingResult("Board Office (AO Chowk) interchange", 24.9266200, 67.0332480));
        LOCATIONS.add(new GeocodingResult("Bolton Market", 24.8507400, 67.0001430));
        LOCATIONS.add(new GeocodingResult("Cantt Bazar", 24.9275560, 67.2047430));
        LOCATIONS.add(new GeocodingResult("CBM University", 24.8121610, 67.1171550));
        LOCATIONS.add(new GeocodingResult("Check Post 2", 24.9151360, 67.1991020));
        LOCATIONS.add(new GeocodingResult("Chowkundi Mor", 24.8595570, 67.2728190));
        LOCATIONS.add(new GeocodingResult("City Court", 24.8559300, 67.0057740));
        LOCATIONS.add(new GeocodingResult("Civic Centre", 24.9006810, 67.0731570));
        LOCATIONS.add(new GeocodingResult("Civil Hospital", 24.8593150, 67.0104010));
        LOCATIONS.add(new GeocodingResult("Clock Tower DHA", 24.7785110, 67.0542490));
        LOCATIONS.add(new GeocodingResult("CMH Malir Cantt", 24.9494810, 67.2143210));
        LOCATIONS.add(new GeocodingResult("COD", 24.9090750, 67.1204980));
        LOCATIONS.add(new GeocodingResult("Colony Gate", 24.8871100, 67.1501420));
        LOCATIONS.add(new GeocodingResult("Dalmia Road", 24.9016540, 67.0984610));
        LOCATIONS.add(new GeocodingResult("Darul Sehat Hospital", 24.9142360, 67.1274880));
        LOCATIONS.add(new GeocodingResult("Daryabad", 24.8660560, 66.9843380));
        LOCATIONS.add(new GeocodingResult("Dawood Chowrangi", 24.8503840, 67.2071910));
        LOCATIONS.add(new GeocodingResult("Dawood Engineering University", 24.8789360, 67.0475070));
        LOCATIONS.add(new GeocodingResult("Defence Mor", 24.8336950, 67.0736860));
        LOCATIONS.add(new GeocodingResult("DHA City Karachi", 25.0409910, 67.4460260));
        LOCATIONS.add(new GeocodingResult("Do Talwar", 24.8213380, 67.0341140));
        LOCATIONS.add(new GeocodingResult("Dockyard", 24.8332990, 66.9719250));
        LOCATIONS.add(new GeocodingResult("Dolmen Mall Clifton", 24.8023500, 67.0305350));
        LOCATIONS.add(new GeocodingResult("Drigh Road Station", 24.8872370, 67.1275410));
        LOCATIONS.add(new GeocodingResult("Dua Restaurant", 24.8590650, 66.9911990));
        LOCATIONS.add(new GeocodingResult("Dumba Goth", 24.9760060, 67.2693180));
        LOCATIONS.add(new GeocodingResult("Enquiry Office (Model Park)", 24.9058170, 67.0309420));
        LOCATIONS.add(new GeocodingResult("Erum Shopping Mall (Shadman No. 2)", 24.9585280, 67.0615440));
        LOCATIONS.add(new GeocodingResult("Essa Nagri", 24.9025300, 67.0663840));
        LOCATIONS.add(new GeocodingResult("FAST University", 24.8569210, 67.2646370));
        LOCATIONS.add(new GeocodingResult("Fawwara Chowk", 24.8537250, 67.0284320));
        LOCATIONS.add(new GeocodingResult("Fisheries", 24.8462530, 66.9772100));
        LOCATIONS.add(new GeocodingResult("Five Star Chowrangi", 24.9427230, 67.0476060));
        LOCATIONS.add(new GeocodingResult("Frere Hall", 24.8475200, 67.0330880));
        LOCATIONS.add(new GeocodingResult("FTC", 24.8587050, 67.0500930));
        LOCATIONS.add(new GeocodingResult("Gizri", 24.8269530, 67.0427170));
        LOCATIONS.add(new GeocodingResult("Gold Mart", 24.8405880, 67.0608020));
        LOCATIONS.add(new GeocodingResult("Gora Qabristan", 24.8555670, 67.0498740));
        LOCATIONS.add(new GeocodingResult("Gulbai", 24.8765870, 66.9698130));
        LOCATIONS.add(new GeocodingResult("Gulistan Colony", 24.8755310, 66.9912050));
        LOCATIONS.add(new GeocodingResult("Gulshan Chowrangi", 24.9243880, 67.0915630));
        LOCATIONS.add(new GeocodingResult("Gulshan-e-Hadeed", 24.8697160, 67.3601650));
        LOCATIONS.add(new GeocodingResult("Gulshan-e-Maymar", 25.0221410, 67.1320040));
        LOCATIONS.add(new GeocodingResult("Guru Mandir", 24.8813600, 67.0380080));
        LOCATIONS.add(new GeocodingResult("Hawksbay", 24.8761670, 66.9040930));
        LOCATIONS.add(new GeocodingResult("Hyderi", 24.9372230, 67.0426940));
        LOCATIONS.add(new GeocodingResult("I.I. Chundrigar Road", 24.8502210, 67.0123290));
        LOCATIONS.add(new GeocodingResult("Ibrahim Hyderi", 24.7975380, 67.1358930));
        LOCATIONS.add(new GeocodingResult("ICI Bridge", 24.8518570, 66.9880310));
        LOCATIONS.add(new GeocodingResult("ICI Flyover", 24.8496080, 66.9887190));
        LOCATIONS.add(new GeocodingResult("Indus Hospital", 24.8165870, 67.1114600));
        LOCATIONS.add(new GeocodingResult("Islamia College", 24.8797820, 67.0461580));
        LOCATIONS.add(new GeocodingResult("Ittehad Town", 24.9001530, 66.9689470));
        LOCATIONS.add(new GeocodingResult("Jackson Market", 24.8239790, 66.9784560));
        LOCATIONS.add(new GeocodingResult("Jahangir Road", 24.8881770, 67.0386060));
        LOCATIONS.add(new GeocodingResult("Jail Chowrangi", 24.8847570, 67.0570540));
        LOCATIONS.add(new GeocodingResult("Jamali Pul", 24.9663280, 67.1116280));
        LOCATIONS.add(new GeocodingResult("Jinnah Avenue", 24.8846290, 67.1754680));
        LOCATIONS.add(new GeocodingResult("Jinnah Bridge", 24.8459460, 66.9929460));
        LOCATIONS.add(new GeocodingResult("Jinnah University", 24.9268980, 67.0300810));
        LOCATIONS.add(new GeocodingResult("Johar Chowrangi", 24.9047290, 67.1136710));
        LOCATIONS.add(new GeocodingResult("Johar Mor", 24.9046670, 67.1135860));
        LOCATIONS.add(new GeocodingResult("Jummah Bazaar (Bayani Center)", 24.9503630, 67.0543770));
        LOCATIONS.add(new GeocodingResult("Jutt Land", 24.8649020, 67.0394140));
        LOCATIONS.add(new GeocodingResult("Kala Pul", 24.8503820, 67.0536260));
        LOCATIONS.add(new GeocodingResult("Kalaboard", 24.8823270, 67.1823280));
        LOCATIONS.add(new GeocodingResult("Kamran Chowrangi", 24.9237190, 67.1377630));
        LOCATIONS.add(new GeocodingResult("Karachi Toll Plaza (M-9)", 24.9821620, 67.2275560));
        LOCATIONS.add(new GeocodingResult("Karimabad", 24.9195530, 67.0556810));
        LOCATIONS.add(new GeocodingResult("Karimi Chowrangi", 25.0110840, 67.0643750));
        LOCATIONS.add(new GeocodingResult("Karsaz", 24.8761600, 67.1010600));
        LOCATIONS.add(new GeocodingResult("Kathore", 25.0072960, 67.3566230));
        LOCATIONS.add(new GeocodingResult("KDA Chowrangi", 24.9314050, 67.0375120));
        LOCATIONS.add(new GeocodingResult("KDA Flats (KDA Chowrangi)", 25.0173590, 67.0640020));
        LOCATIONS.add(new GeocodingResult("Keamari", 24.8218890, 66.9840530));
        LOCATIONS.add(new GeocodingResult("Khadda Market", 24.8134760, 67.0499540));
        LOCATIONS.add(new GeocodingResult("Khaddi Stop", 24.8406310, 67.1613790));
        LOCATIONS.add(new GeocodingResult("Khayaban-e-Ittehad", 24.8028190, 67.0776290));
        LOCATIONS.add(new GeocodingResult("Khayaban-e-Shamsheer", 24.8174150, 67.0520670));
        LOCATIONS.add(new GeocodingResult("Khokhrapar", 24.9033730, 67.2088450));
        LOCATIONS.add(new GeocodingResult("Korangi Crossing", 24.8170250, 67.1079530));
        LOCATIONS.add(new GeocodingResult("Korangi No. 5", 24.8265760, 67.1328880));
        LOCATIONS.add(new GeocodingResult("KPT", 24.8452610, 66.9937290));
        LOCATIONS.add(new GeocodingResult("KPT Interchange", 24.8313140, 67.0799990));
        LOCATIONS.add(new GeocodingResult("Lal Kothi", 24.8621500, 67.0690640));
        LOCATIONS.add(new GeocodingResult("Lalukhet", 24.8997620, 67.0448090));
        LOCATIONS.add(new GeocodingResult("Lasbela Chowk", 24.8857550, 67.0345340));
        LOCATIONS.add(new GeocodingResult("Liaquat National Hospital", 24.8902160, 67.0684120));
        LOCATIONS.add(new GeocodingResult("Liaquatabad No. 10", 24.9041360, 67.0532710));
        LOCATIONS.add(new GeocodingResult("Light House", 24.8544380, 67.0070720));
        LOCATIONS.add(new GeocodingResult("Lines Area", 24.8651280, 67.0354350));
        LOCATIONS.add(new GeocodingResult("Lucky Star Saddar", 24.8570650, 67.0331650));
        LOCATIONS.add(new GeocodingResult("M.T. Khan Road", 24.8450260, 66.9929710));
        LOCATIONS.add(new GeocodingResult("Malir 15", 24.8790240, 67.1882640));
        LOCATIONS.add(new GeocodingResult("Malir Cantt Check Post 5", 24.9481490, 67.1830430));
        LOCATIONS.add(new GeocodingResult("Malir Cantt Check Post 6", 24.9126600, 67.1917460));
        LOCATIONS.add(new GeocodingResult("Malir Halt", 24.8844270, 67.1745530));
        LOCATIONS.add(new GeocodingResult("Malir Mandir", 24.8754710, 67.1933310));
        LOCATIONS.add(new GeocodingResult("Malir Session Court", 24.8737580, 67.1943190));
        LOCATIONS.add(new GeocodingResult("Manzil Pump", 24.8549800, 67.2289430));
        LOCATIONS.add(new GeocodingResult("Masjid-e-Ayesha", 24.8021320, 67.0775100));
        LOCATIONS.add(new GeocodingResult("Mauch Goth", 24.8942380, 66.9752060));
        LOCATIONS.add(new GeocodingResult("Mauripur", 24.8685540, 66.9180650));
        LOCATIONS.add(new GeocodingResult("Mauripur Truck Adda", 24.8696420, 66.9535070));
        LOCATIONS.add(new GeocodingResult("Mausamiyat Chowrangi", 24.9374830, 67.1445080));
        LOCATIONS.add(new GeocodingResult("Maymar Extension", 25.0165720, 67.1181800));
        LOCATIONS.add(new GeocodingResult("Maymar Mor", 24.9857160, 67.1303050));
        LOCATIONS.add(new GeocodingResult("Memon Goth", 24.9104150, 67.2248530));
        LOCATIONS.add(new GeocodingResult("Metropole", 24.8515520, 67.0311960));
        LOCATIONS.add(new GeocodingResult("Millennium Mall", 24.9006090, 67.1157070));
        LOCATIONS.add(new GeocodingResult("Miran Naka", 24.8794840, 66.9956480));
        LOCATIONS.add(new GeocodingResult("Mobile Market", 24.8633450, 67.0254200));
        LOCATIONS.add(new GeocodingResult("Model Colony", 24.9068330, 67.1894180));
        LOCATIONS.add(new GeocodingResult("Model Colony Mor", 24.9068330, 67.1894180));
        LOCATIONS.add(new GeocodingResult("Murghi Khana", 24.8604400, 67.2089270));
        LOCATIONS.add(new GeocodingResult("Naddi Kinara", 24.9108170, 67.2243520));
        LOCATIONS.add(new GeocodingResult("NADRA Center Malir", 24.8773050, 67.1902420));
        LOCATIONS.add(new GeocodingResult("Nagan Chowrangi", 24.9658570, 67.0666420));
        LOCATIONS.add(new GeocodingResult("Nasir Jump", 24.8204630, 67.1251140));
        LOCATIONS.add(new GeocodingResult("Natha Khan Bridge", 24.8870740, 67.1433630));
        LOCATIONS.add(new GeocodingResult("National Medical Centre", 24.8466360, 67.0558430));
        LOCATIONS.add(new GeocodingResult("National Stadium", 24.8928040, 67.0829380));
        LOCATIONS.add(new GeocodingResult("Naval Colony", 24.9442080, 66.9338300));
        LOCATIONS.add(new GeocodingResult("Nawaz Sharif Park", 25.0193570, 67.1250920));
        LOCATIONS.add(new GeocodingResult("Nazimabad Eidgah Ground", 24.9115630, 67.0298450));
        LOCATIONS.add(new GeocodingResult("Nazimabad No. 1", 24.8997560, 67.0304090));
        LOCATIONS.add(new GeocodingResult("Nazimabad Petrol Pump", 24.9167540, 67.0334260));
        LOCATIONS.add(new GeocodingResult("New Sabzi Mandi", 24.9934030, 67.1543250));
        LOCATIONS.add(new GeocodingResult("New Town", 24.8894670, 67.0607920));
        LOCATIONS.add(new GeocodingResult("NIPA", 24.9178220, 67.0971370));
        LOCATIONS.add(new GeocodingResult("Numaish", 24.8730170, 67.0361940));
        LOCATIONS.add(new GeocodingResult("Nursery", 24.8601890, 67.0622460));
        LOCATIONS.add(new GeocodingResult("PAF Base Faisal", 24.8808970, 67.1171680));
        LOCATIONS.add(new GeocodingResult("Pak Tower", 24.8156780, 67.0298040));
        LOCATIONS.add(new GeocodingResult("Pakistan Marine Academy", 24.8669370, 66.9326570));
        LOCATIONS.add(new GeocodingResult("PARCO", 24.8041310, 67.1356490));
        LOCATIONS.add(new GeocodingResult("Patel Para (Guru Mandir)", 24.8812690, 67.0381200));
        LOCATIONS.add(new GeocodingResult("Peoples Secretariat Chowrangi", 24.8771540, 67.0437270));
        LOCATIONS.add(new GeocodingResult("Phase 2", 24.9327410, 67.1909300));
        LOCATIONS.add(new GeocodingResult("PIB Colony", 24.8909520, 67.0568490));
        LOCATIONS.add(new GeocodingResult("PIDC", 24.8465160, 67.0248440));
        LOCATIONS.add(new GeocodingResult("Pone Panch Chowrangi", 24.9378350, 67.0059930));
        LOCATIONS.add(new GeocodingResult("Port Qasim Chowrangi", 24.8662740, 67.3001760));
        LOCATIONS.add(new GeocodingResult("Power House Chowrangi", 24.9857120, 67.0656830));
        LOCATIONS.add(new GeocodingResult("Press Club", 24.8562510, 67.0195300));
        LOCATIONS.add(new GeocodingResult("Prince Aly Boys School", 24.8687900, 67.1999050));
        LOCATIONS.add(new GeocodingResult("Punjab Chowrangi", 24.8302700, 67.0456510));
        LOCATIONS.add(new GeocodingResult("Qayyumabad", 24.8294190, 67.0807680));
        LOCATIONS.add(new GeocodingResult("Quaid-e-Azam Square Malir Cantt", 24.9309770, 67.2054410));
        LOCATIONS.add(new GeocodingResult("Quaidabad", 24.8551280, 67.2117440));
        LOCATIONS.add(new GeocodingResult("Rahat Park", 24.8154310, 67.0754550));
        LOCATIONS.add(new GeocodingResult("Razzakabad", 24.8641820, 67.2926540));
        LOCATIONS.add(new GeocodingResult("RCD Ground", 24.8994490, 67.1974580));
        LOCATIONS.add(new GeocodingResult("Regent Plaza", 24.8548510, 67.0399150));
        LOCATIONS.add(new GeocodingResult("Rim Jhim Tower", 24.9404480, 67.1598770));
        LOCATIONS.add(new GeocodingResult("Road 2400 (Aisha Complex)", 24.9917870, 67.0655690));
        LOCATIONS.add(new GeocodingResult("Road 4200 (Saleem Centre)", 24.9779290, 67.0665230));
        LOCATIONS.add(new GeocodingResult("Saeedabad", 24.9236720, 66.9457140));
        LOCATIONS.add(new GeocodingResult("Safoora Chowrangi", 24.9391380, 67.1560820));
        LOCATIONS.add(new GeocodingResult("Sakhi Hasan", 24.9548770, 67.0580540));
        LOCATIONS.add(new GeocodingResult("Sanitary Market (Gulbahar)", 24.8947830, 67.0307040));
        LOCATIONS.add(new GeocodingResult("Saudabad Chowrangi", 24.9008300, 67.2013090));
        LOCATIONS.add(new GeocodingResult("Shafiq Mor", 24.9572650, 67.0762030));
        LOCATIONS.add(new GeocodingResult("Shah Faisal Colony", 24.8810960, 67.1452140));
        LOCATIONS.add(new GeocodingResult("Shaheen Complex", 24.8508520, 67.0195200));
        LOCATIONS.add(new GeocodingResult("Shan Chowrangi", 24.8389140, 67.1211410));
        LOCATIONS.add(new GeocodingResult("Sher Shah", 24.8894380, 66.9830870));
        LOCATIONS.add(new GeocodingResult("Sindh High Court", 24.8561950, 67.0211580));
        LOCATIONS.add(new GeocodingResult("Singer Chowrangi", 24.8470850, 67.1596300));
        LOCATIONS.add(new GeocodingResult("Sir Syed University", 24.9157000, 67.0928000));
        LOCATIONS.add(new GeocodingResult("Sohrab Goth", 24.9450510, 67.0857130));
        LOCATIONS.add(new GeocodingResult("Steel Mill Mor", 24.8616600, 67.3247230));
        LOCATIONS.add(new GeocodingResult("Steel Town", 24.8600200, 67.3361870));
        LOCATIONS.add(new GeocodingResult("Submarine Chowk", 24.8290450, 67.0419610));
        LOCATIONS.add(new GeocodingResult("Surjani Chowrangi (4K Chowrangi)", 25.0050320, 67.0647320));
        LOCATIONS.add(new GeocodingResult("Taj Complex", 24.8685110, 67.0311990));
        LOCATIONS.add(new GeocodingResult("Tank Chowk", 24.9125580, 67.1859870));
        LOCATIONS.add(new GeocodingResult("Teen Hatti", 24.8922540, 67.0434950));
        LOCATIONS.add(new GeocodingResult("Teen Talwar", 24.8338180, 67.0336660));
        LOCATIONS.add(new GeocodingResult("Teen Talwar 3", 24.8338180, 67.0336660));
        LOCATIONS.add(new GeocodingResult("TMO Office (Orangi Town)", 24.9502450, 66.9939480));
        LOCATIONS.add(new GeocodingResult("Tower", 24.8479350, 66.9953700));
        LOCATIONS.add(new GeocodingResult("U.P. More", 24.9734820, 67.0667380));
        LOCATIONS.add(new GeocodingResult("UP Mor", 24.9722530, 67.0666780));
        LOCATIONS.add(new GeocodingResult("Urdu Bazar", 24.8590370, 67.0169940));
        LOCATIONS.add(new GeocodingResult("Usmania", 24.9851670, 67.2970410));
        LOCATIONS.add(new GeocodingResult("Water Pump", 24.9368880, 67.0759820));
        LOCATIONS.add(new GeocodingResult("X-20", 24.9312960, 67.2044990));
        LOCATIONS.add(new GeocodingResult("Yousuf Goth", 24.9569350, 66.9254350));
        LOCATIONS.add(new GeocodingResult("Zaibunnisa Street", 24.8621030, 67.0266040));
        LOCATIONS.add(new GeocodingResult("Zainab Market", 24.8557040, 67.0282720));
        LOCATIONS.add(new GeocodingResult("Ziauddin Hospital Clifton", 24.8170000, 67.0067390));
    }


    private OfflineLocationRepository() { }

    public static List<GeocodingResult> searchLocations(String query) {
        List<GeocodingResult> matches = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) return matches;

        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        for (GeocodingResult location : LOCATIONS) {
            if (location.displayName.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                matches.add(location);
            }
        }

        Collections.sort(matches, new Comparator<GeocodingResult>() {
            @Override
            public int compare(GeocodingResult first, GeocodingResult second) {
                boolean firstStarts = first.displayName.toLowerCase(Locale.ROOT).startsWith(normalizedQuery);
                boolean secondStarts = second.displayName.toLowerCase(Locale.ROOT).startsWith(normalizedQuery);
                if (firstStarts != secondStarts) return firstStarts ? -1 : 1;
                return first.displayName.compareToIgnoreCase(second.displayName);
            }
        });

        int resultLimit = Math.min(matches.size(), 10);
        return new ArrayList<>(matches.subList(0, resultLimit));
    }

    public static List<GeocodingResult> getAllLocations() {
        return new ArrayList<>(LOCATIONS);
    }
}
