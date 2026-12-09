import groovy.json.JsonBuilder
import org.apache.commons.collections.iterators.ArrayListIterator;
import org.bonitasoft.console.common.server.page.*;
import org.bonitasoft.engine.api.ProcessAPI;
import org.bonitasoft.engine.session.Session;
import java.util.Calendar;
import javax.servlet.http.HttpServletRequest;
import org.bonitasoft.engine.bdm.BusinessObjectDAOFactory
import org.bonitasoft.engine.session.APISession
import org.bonitasoft.engine.search.SearchOptionsBuilder
import org.bonitasoft.engine.api.TenantAPIAccessor
import org.bonitasoft.engine.identity.UserSearchDescriptor
import javax.servlet.http.HttpServletRequest
import com.cr895.model.D9ea29jAgent;
import com.cr895.model.D9ea29jAgentDAO;
//import java.lang.StringBuffer;


import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import java.sql.*;
import java.util.Map;
import java.util.UUID;


import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;



public class Get implements RestApiController {

    @Override
    RestApiResponse doHandle(HttpServletRequest request, PageResourceProvider pageResourceProvider, PageContext pageContext, RestApiResponseBuilder apiResponseBuilder, RestApiUtil restApiUtil) {
        // Logger for debug
        def logger = restApiUtil.logger
        def mesParams = request.getParameterMap();

        java.util.logging.Logger.getLogger("org.bonitasoft").warning("" + mesParams);

        //logger.warning("API PARAMS : " + mesParams);



        // To retrieve query parameters use the request.getParameter(..) method.

        //Traitement du paramètre t (FROM TABLE) de la requête
        String sTable = "";
        if(request.getParameter("t") != null)
        {
            sTable = request.getParameter("t");
        }

        //Traitement du paramètre type ("INSERT"/"UPDATE"/"REPLACE") de la requête
        String sType = "";
        if(request.getParameter("type") != null)
        {
            sType = request.getParameter("type");
        }
        else
        {
            sType = "UPDATE";
        }

        //Traitement du paramètre w (WHERE) de la requête
        String sWhere = "";
        if(request.getParameter("w") != null)
        {
            sWhere = request.getParameter("w");
        }

        //Traitement du paramètre SET  de la requête
        String sSet = "";
        if(request.getParameter("s") != null)
                {
                    sSet = request.getParameter("s");
                }


        //Traitement du paramètre into de la requête
        String sInto = "";
        if(request.getParameter("cols") != null)
        {
            sInto = request.getParameter("cols");
        }

        //Traitement du paramètre sVal  de la requête
        String sVal = "";
        if(request.getParameter("values") != null)
        {
            sVal = request.getParameter("values");
        }

        //Traitement du paramètre Req  de la requête
        String Req = "";
        if(request.getParameter("Req") != null)
        {
            Req = request.getParameter("Req");
        }

        //Recuperation du fichier pour requete
        String line = "";
        JSONObject myobj;

        if (sType== "JSON")
        {
            //StringBuffer jb = new StringBuffer();

            StringBuilder buffer = new StringBuilder();
            BufferedReader reader = request.getReader();
            while ((line = reader.readLine()) != null) {
                buffer.append(line);
                //buffer.append(System.lineSeparator());
            }
            line = buffer.toString();
            line = line.replace("\\","");
            java.util.logging.Logger.getLogger("org.bonitasoft").warning("JSON Body  :" + line.toString());
            try
            {
                //  JSONObject myobj = new JSONObject(line);
                myobj =  (JSONObject) new JSONParser().parse(line);
                line =  myobj.toString();

            }catch (Exception e) {
                java.util.logging.Logger.getLogger("org.bonitasoft").warning("Erreur JSON  :" + e.toString());
                line = "erreur" + e.toString();
            }

        }


        //-----------CONNEXION BDD EXTERNE-------------
        Context initCtx = new InitialContext();
        Context envCtx = (Context) initCtx.lookup("java:/comp/env/");
        // Look up our data source (Cherche la dataSource nommée du fichier bonita.xml)
        DataSource ds = (DataSource) envCtx.lookup("cnnPPC_BONITA");
        // Allocate and use a connection from the pool
        Connection conn = ds.getConnection();
        //logger.info("Connexion OK");
        //---------------------------------------------


        //REQUETE
        String sSQL ="";
        if (sType=="UPDATE")
        {
            sSQL = "UPDATE " + sTable + " SET " + sSet;
                 if (sWhere.length()>0)
                    {
                        sWhere = sWhere.replace('*','%');
                        sSQL += " WHERE " + sWhere;
                    }
        }
        if (sType=="INSERT")
        {
            sSQL = "INSERT INTO " + sTable + " (" + sInto + ") VALUES " + sVal ;
        }
        if (sType=="DELETE")
        {
            sSQL = "DELETE FROM " + sTable ;
            if (sWhere.length()>0)
            {
                sWhere = sWhere.replace('*','%');
                sSQL += " WHERE " + sWhere;
            }
        }
        if (sType=="INSERTSELECT")
        {
            //sSQL = "TRUNCATE TABLE " + sTable + "";
            sSQL = " INSERT INTO " + sTable ;
            if (sInto.length()>0)
            {sSQL+= " (" + sInto + ")"; }

            sSQL +=" SELECT " + sVal ;
        }
        if (sType=="LIBRE")
        {
            sSQL =  Req ;
        }



        try
            {
            if (sType=="JSON")
                {
                sSQL =  myobj.get("req") ;
                    sSQL = sSQL.replaceAll("''",'"');
                }
            }
        catch (Exception e) {
            java.util.logging.Logger.getLogger("org.bonitasoft").warning("Req SQL JSON ERREUR : " + sSQL);
            java.util.logging.Logger.getLogger("org.bonitasoft").warning("Req SQL JSON ERREUR : " + e.toString());
            line += "    //   ERREUR : " + e.toString();
            }


        java.util.logging.Logger.getLogger("org.bonitasoft").warning("Req SQL : " + sSQL);



        try{        //APPEL BDD - Remplissage ResultSet
            Statement statement = conn.createStatement();
            Boolean rs = statement.executeUpdate(sSQL);
            conn.close();



        //value response object
            Map<String, String> response = [:];

            response.put("Retour", rs.toString());
            response.put("SQL" , sSQL);
            response.put("line", line);
        //    response.put("json",jsonObject.toString());
        response.putAll(request.parameterMap);

        //Never touch
        apiResponseBuilder.with {
            withResponse new JsonBuilder(response).toPrettyString();
            build();
        }

        }
        catch (Exception e)
        {
            java.util.logging.Logger.getLogger("org.bonitasoft").severe("PPC ERREUR : " + e.toString());

        }
        finally {
            conn.close();
        }
    }
}
