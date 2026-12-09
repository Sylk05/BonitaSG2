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


import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import java.sql.*;
import java.util.Map;
import java.util.UUID;



public class Get implements RestApiController {

    @Override
    RestApiResponse doHandle(HttpServletRequest request, PageResourceProvider pageResourceProvider, PageContext pageContext, RestApiResponseBuilder apiResponseBuilder, RestApiUtil restApiUtil) {
        // Logger for debug
        def logger = restApiUtil.logger

        //logger.info("TEST");

        // To retrieve query parameters use the request.getParameter(..) method.

        //Traitement du paramètre t (FROM TABLE) de la requête
        String sTable = "";
        if(request.getParameter("t") != null)
        {
            sTable = request.getParameter("t");
        }

        //Traitement du paramètre w (WHERE) de la requête
        String sWhere = "";
        if(request.getParameter("w") != null)
        {
            sWhere = request.getParameter("w");
        }

        //Traitement du paramètre s (SELECT) de la requête
        String sSelect = "*";
        if(request.getParameter("s") != null)
                {
                    sSelect = request.getParameter("s");
                }

        //Traitement du paramètre o (ORDER BY) de la requête
        String sOrder = "";
        if(request.getParameter("o") != null)
        {
            sOrder = " ORDER BY " + request.getParameter("o");
        }

		//Traitement du paramètre g (GROUP BY) de la requête
        String sGroupe = "";
        if(request.getParameter("g") != null)
        {
            sGroupe = " GROUP BY " + request.getParameter("g");
            sGroupe = sGroupe.replace('$plus$','+');
        }

        //Traitement du paramètre as (AS) de la requête
        String sAS = "";
        if(request.getParameter("as") != null)
        {
            sAS =  request.getParameter("as");
        }
        else
        {
            sAS = sTable;
        }

        //Traitement du paramètre c (TOP) de la requête
        String sTop = " TOP 100 ";
        if(request.getParameter("c") != null)
        {
            if (request.getParameter("c") == "0")
            {
                sTop = "";
            }
            else
            {
                sTop = " TOP " + request.getParameter("c");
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
        String sSQL = "SELECT " + sTop + " " + sSelect + " from " + sTable;
        if (sWhere.length()>0)
        {
            sWhere = sWhere.replace('*','%');
            sSQL += " WHERE " + sWhere;
        }
        if (sGroupe.length()>0)
        {
            sSQL += sGroupe;
        }
        sSQL +=  sOrder;


                //APPEL BDD - Remplissage ResultSet
        try
        {
            Statement statement = conn.createStatement();
            ResultSet rs = statement.executeQuery(sSQL);
            ResultSetMetaData metadata = rs.getMetaData();



        //logger.info("nb colonnes : " + metadata.columnCount.toString());



        //Affectation ArrayList()
        ArrayList maListeAgents = new ArrayList();
        while (rs.next()) {
            HashMap<String, Object> agent = new HashMap<>();
            for (int i=1; i<= metadata.columnCount; i++)
            {
                //logger.info("col : " + metadata.getColumnName(i) + ":" + rs.getString(i));
                //agent.put(metadata.getColumnName(i),rs.getString(i));
                agent.put(metadata.getColumnName(i), rs.getObject(i));
                //java.util.logging.Logger.getLogger("org.bonitasoft").warning(metadata.getColumnName(i) + " - " + rs.getObject(i) + " - " + (rs.getObject(i) == null ? "-null-" : rs.getObject(i).getClass()));
            }
            //agent.put("DENOMINATION",rs.getString("Denomination"));
            //agent.put("LOGIN",rs.getString("Login"));
            //agent.put("CR",rs.getString("TX_AGENTS_CR"));

            maListeAgents.add(agent);
        }

            //java.util.logging.Logger.getLogger("org.bonitasoft").warning("Locale : " + Locale.getDefault());
            //value response object
            Map<String, String> response = [:];
            response.put(sAS, maListeAgents);
			response.putAll(request.parameterMap);

            //java.util.logging.Logger.getLogger("org.bonitasoft").warning(new JsonBuilder(response).toPrettyString());


            //Never touch
            apiResponseBuilder.with {
                withResponse new JsonBuilder(response).toPrettyString();
                build();
            }

        }
        catch (Exception e)
        {

        }
        finally {
            conn.close();
        }


    }
}