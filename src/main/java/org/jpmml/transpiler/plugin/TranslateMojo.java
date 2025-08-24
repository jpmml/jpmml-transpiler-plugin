/*
 * Copyright (c) 2025 Villu Ruusmann
 *
 * This file is part of JPMML-Transpiler
 *
 * JPMML-Transpiler is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * JPMML-Transpiler is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with JPMML-Transpiler.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.jpmml.transpiler.plugin;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

import com.sun.codemodel.CodeWriter;
import com.sun.codemodel.JCodeModel;
import com.sun.codemodel.writer.FileCodeWriter;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;
import org.dmg.pmml.PMML;
import org.jpmml.model.PMMLUtil;
import org.jpmml.translator.ExpressionTranslatorFactory;
import org.jpmml.translator.JResourceInitializerFactory;
import org.jpmml.translator.ModelTranslatorFactory;
import org.jpmml.transpiler.TranspilerUtil;

@Mojo (
	name = "translate",
	defaultPhase = LifecyclePhase.GENERATE_SOURCES,
	requiresDependencyResolution = ResolutionScope.RUNTIME
)
public class TranslateMojo extends AbstractMojo {

	@Parameter (
		defaultValue = "${project}",
		required = true,
		readonly = true
	)
	MavenProject project;

	@Parameter (
		required = true
	)
	private File inputFile = null;

	@Parameter (
		defaultValue = "${project.build.directory}/generated-sources/jpmml-transpiler"
	)
	private File sourcesOutputDir = null;

	@Parameter (
		defaultValue = "${project.build.directory}/target/classes"
	)
	private File resourcesOutputDir = null;

	@Parameter
	private String className = null;

	@Parameter
	private String resourceInitializer = null;

	@Parameter
	private Boolean translateModels = null;

	@Parameter
	private Boolean translateExpressions = null;


	@Override
	public void execute() throws MojoExecutionException {

		if(this.resourceInitializer != null){
			JResourceInitializerFactory.setImplementationClass(this.resourceInitializer);
		} // End if

		if(this.translateModels != null){
			ModelTranslatorFactory.setEnabled(this.translateModels);
		} // End if

		if(this.translateExpressions != null){
			ExpressionTranslatorFactory.setEnabled(this.translateExpressions);
		}

		try {
			PMML pmml;

			try(InputStream is = new FileInputStream(this.inputFile)){
				pmml = PMMLUtil.unmarshal(is);
			}

			JCodeModel codeModel = TranspilerUtil.translate(pmml, this.className);

			CodeWriter sourcesCodeWriter = new FileCodeWriter(ensureDirectory(this.sourcesOutputDir), "UTF-8");
			CodeWriter resourcesCodeWriter = new FileCodeWriter(ensureDirectory(this.resourcesOutputDir));

			codeModel.build(sourcesCodeWriter, resourcesCodeWriter);
		} catch(Exception e){
			throw new MojoExecutionException("Failed to translate PMML to Java", e);
		}
	}

	static
	private File ensureDirectory(File file){

		if(!file.exists()){
			file.mkdirs();
		}

		return file;
	}
}